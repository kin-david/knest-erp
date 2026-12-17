package ke.boxofart.erp.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.entity.*;
import ke.boxofart.erp.repository.*;
import ke.boxofart.erp.service.EmailNotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class PortalApiController {
    private final PortalContentRepository contentRepository;
    private final PortalOrderRepository orderRepository;
    private final PortalMessageRepository messageRepository;
    private final PortalAdminUserRepository adminRepository;
    private final PortalActivityLogRepository activityRepository;
    private final ObjectMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailService;

    public PortalApiController(PortalContentRepository contentRepository,
                               PortalOrderRepository orderRepository,
                               PortalMessageRepository messageRepository,
                               PortalAdminUserRepository adminRepository,
                               PortalActivityLogRepository activityRepository,
                               ObjectMapper mapper,
                               PasswordEncoder passwordEncoder,
                               EmailNotificationService emailService) {
        this.contentRepository = contentRepository;
        this.orderRepository = orderRepository;
        this.messageRepository = messageRepository;
        this.adminRepository = adminRepository;
        this.activityRepository = activityRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    // ---------------- Public content API (drives the website live) ----------------
    @GetMapping("/public/content")
    public ResponseEntity<?> publicContent(@RequestParam(required = false) String kind) {
        Map<String, List<Object>> result = new LinkedHashMap<>();
        List<PortalContent> rows = (kind == null || kind.isBlank())
                ? contentRepository.findAll().stream().filter(PortalContent::isActive).toList()
                : contentRepository.findByContentKindAndActiveTrueOrderById(kind);
        for (PortalContent row : rows) {
            result.computeIfAbsent(row.getContentKind(), k -> new ArrayList<>())
                    .add(parse(row.getPayloadJson()));
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/public/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("ok", true, "service", "BOX OF ART shared portal API"));
    }

    @PostMapping("/public/orders")
    public ResponseEntity<?> createOrder(@RequestBody Map<String, Object> body) {
        PortalOrder order = new PortalOrder();
        order.setCustomerName(str(body, "customerName", "Guest"));
        order.setCustomerEmail(str(body, "customerEmail", ""));
        order.setCustomerPhone(str(body, "customerPhone", ""));
        order.setItemsJson(write(body.getOrDefault("items", List.of())));
        order.setTotal(toDecimal(body.get("total")));
        order.setStatus("PENDING");
        orderRepository.save(order);
        logActivity("Public Website", "VISITOR", "ORDER_CREATED", "ORDER", String.valueOf(order.getId()),
                order.getCustomerName() + " placed an order worth " + order.getTotal());
        return ResponseEntity.ok(Map.of("ok", true, "orderId", order.getId()));
    }

    @PostMapping("/public/messages")
    public ResponseEntity<?> createMessage(@RequestBody Map<String, Object> body) {
        String threadKey = str(body, "threadId", UUID.randomUUID().toString());
        PortalMessage message = new PortalMessage();
        message.setThreadKey(threadKey);
        message.setUserName(str(body, "userName", "Website Visitor"));
        message.setUserEmail(str(body, "userEmail", ""));
        message.setUserPhone(str(body, "userPhone", ""));
        message.setSubject(str(body, "subject", "Website enquiry"));
        message.setBody(str(body, "text", ""));
        message.setSenderType("USER");
        message.setSenderName(message.getUserName());
        message.setRead(false);
        messageRepository.save(message);
        logActivity("Public Website", "VISITOR", "MESSAGE_RECEIVED", "MESSAGE", threadKey,
                "New enquiry from " + message.getUserName());
        return ResponseEntity.ok(Map.of("ok", true, "threadId", threadKey, "id", message.getId()));
    }

    @GetMapping("/public/messages/{threadId}")
    public ResponseEntity<?> thread(@PathVariable String threadId) {
        return ResponseEntity.ok(messageRepository.findByThreadKeyOrderByIdAsc(threadId));
    }

    // ---------------- Admin session & authorization ----------------
    @PostMapping("/admin/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String username = str(body, "username", "");
        String password = str(body, "password", "");
        Optional<PortalAdminUser> found = adminRepository.findByUsernameIgnoreCase(username);
        if (found.isEmpty() || !found.get().isActive() || !passwordEncoder.matches(password, found.get().getPasswordHash())) {
            return ResponseEntity.status(401).body(Map.of("ok", false, "message", "Invalid admin credentials."));
        }
        PortalAdminUser admin = found.get();
        HttpSession session = request.getSession(true);
        session.setAttribute("portalAdminId", admin.getId());
        session.setAttribute("portalAdminUsername", admin.getUsername());
        establishSpringSession(admin, session);
        logActivity(admin.getFullName(), admin.getRole(), "ADMIN_LOGIN", "ADMIN", admin.getUsername(), "Signed in to admin workspace");
        return ResponseEntity.ok(sessionUser(admin));
    }

    @GetMapping("/admin/session")
    public ResponseEntity<?> session(HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return ResponseEntity.status(401).body(Map.of("authenticated", false));
        return ResponseEntity.ok(sessionUser(admin));
    }

    @PostMapping("/admin/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin != null) logActivity(admin.getFullName(), admin.getRole(), "ADMIN_LOGOUT", "ADMIN", admin.getUsername(), "Signed out");
        HttpSession session = request.getSession(false);
        SecurityContextHolder.clearContext();
        if (session != null) session.invalidate();
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/admin/dashboard")
    public ResponseEntity<?> dashboard(HttpServletRequest request) {
        if (currentAdmin(request) == null) return unauthorized();
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("brands", countContent("BRAND"));
        data.put("applications", countContent("APPLICATION"));
        data.put("services", countContent("SERVICE"));
        data.put("orders", orderRepository.count());
        data.put("ordersThisMonth", orderRepository.findAll().stream()
                .filter(o -> o.getCreatedAt() != null && !o.getCreatedAt().toLocalDate().isBefore(monthStart)).count());
        data.put("enquiries", messageRepository.countBySenderTypeAndReadFalse("USER"));
        data.put("messages", messageRepository.findAll().size());
        data.put("activity", activityRepository.findTop50ByOrderByIdDesc());
        return ResponseEntity.ok(data);
    }

    @GetMapping("/admin/content/{kind}")
    public ResponseEntity<?> adminContent(@PathVariable String kind, HttpServletRequest request) {
        if (currentAdmin(request) == null) return unauthorized();
        Map<String, Object> result = new LinkedHashMap<>();
        for (PortalContent row : contentRepository.findByContentKindAndActiveTrueOrderById(kind)) {
            result.put(row.getContentKey(), parse(row.getPayloadJson()));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/admin/content/{kind}/{key}")
    public ResponseEntity<?> saveContent(@PathVariable String kind, @PathVariable String key,
                                         @RequestBody Object payload, HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        PortalContent row = contentRepository.findByContentKindAndContentKey(kind, key).orElseGet(() -> new PortalContent(kind, key, ""));
        row.setPayloadJson(write(payload));
        contentRepository.save(row);
        logActivity(admin.getFullName(), admin.getRole(), "CONTENT_SAVED", kind, key, "Published to public website");
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/admin/content/{kind}/{key}")
    public ResponseEntity<?> deleteContent(@PathVariable String kind, @PathVariable String key,
                                            HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        Optional<PortalContent> found = contentRepository.findByContentKindAndContentKey(kind, key);
        if (found.isEmpty()) return ResponseEntity.notFound().build();
        contentRepository.delete(found.get());
        logActivity(admin.getFullName(), admin.getRole(), "CONTENT_REMOVED", kind, key, "Removed from public website");
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/admin/orders")
    public ResponseEntity<?> orders(HttpServletRequest request) {
        if (currentAdmin(request) == null) return unauthorized();
        return ResponseEntity.ok(orderRepository.findAllByOrderByCreatedAtDesc());
    }

    @PatchMapping("/admin/orders/{id}/status")
    public ResponseEntity<?> orderStatus(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                         HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        Optional<PortalOrder> found = orderRepository.findById(id);
        if (found.isEmpty()) return ResponseEntity.notFound().build();
        PortalOrder order = found.get();
        order.setStatus(str(body, "status", order.getStatus()));
        orderRepository.save(order);
        logActivity(admin.getFullName(), admin.getRole(), "ORDER_STATUS_CHANGED", "ORDER", String.valueOf(id), "Status: " + order.getStatus());
        return ResponseEntity.ok(order);
    }

    @GetMapping("/admin/messages")
    public ResponseEntity<?> messages(HttpServletRequest request) {
        if (currentAdmin(request) == null) return unauthorized();
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (PortalMessage message : messageRepository.findAllByOrderByIdDesc()) {
            result.computeIfAbsent(message.getThreadKey(), k -> {
                Map<String, Object> thread = new LinkedHashMap<>();
                thread.put("threadKey", k);
                return thread;
            }).put("messages", messageRepository.findByThreadKeyOrderByIdAsc(message.getThreadKey()));
        }
        result.values().forEach(thread -> {
            @SuppressWarnings("unchecked")
            List<PortalMessage> conversation = (List<PortalMessage>) thread.get("messages");
            PortalMessage first = conversation.get(0);
            thread.put("userName", first.getUserName());
            thread.put("userEmail", first.getUserEmail());
            thread.put("userPhone", first.getUserPhone());
            thread.put("subject", first.getSubject());
            thread.put("assignedTo", conversation.stream().map(PortalMessage::getAssignedTo)
                    .filter(Objects::nonNull).reduce((a, b) -> b).orElse(""));
        });
        return ResponseEntity.ok(result.values());
    }

    @PostMapping("/admin/messages/{threadId}/read")
    public ResponseEntity<?> markRead(@PathVariable String threadId, HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        for (PortalMessage m : messageRepository.findByThreadKeyOrderByIdAsc(threadId)) {
            m.setRead(true);
            messageRepository.save(m);
        }
        logActivity(admin.getFullName(), admin.getRole(), "MESSAGE_READ", "MESSAGE", threadId, "Conversation marked as read");
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/admin/messages/{threadId}/assign")
    public ResponseEntity<?> assign(@PathVariable String threadId, @RequestBody Map<String, Object> body,
                                    HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        if (!canManageMessages(admin)) return forbidden("Your role can read messages but cannot assign them.");
        String assignee = str(body, "assignee", admin.getUsername());
        for (PortalMessage m : messageRepository.findByThreadKeyOrderByIdAsc(threadId)) {
            m.setAssignedTo(assignee);
            messageRepository.save(m);
        }
        logActivity(admin.getFullName(), admin.getRole(), "MESSAGE_ASSIGNED", "MESSAGE", threadId, "Assigned to " + assignee);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/admin/messages/{threadId}/reply")
    public ResponseEntity<?> reply(@PathVariable String threadId, @RequestBody Map<String, Object> body,
                                   HttpServletRequest request) {
        PortalAdminUser admin = currentAdmin(request);
        if (admin == null) return unauthorized();
        if (!canManageMessages(admin)) return forbidden("Only Marketing and the CEO's office can reply to website users.");
        String text = str(body, "text", "").trim();
        if (text.isEmpty()) return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "Reply cannot be empty."));
        List<PortalMessage> thread = messageRepository.findByThreadKeyOrderByIdAsc(threadId);
        if (thread.isEmpty()) return ResponseEntity.notFound().build();
        PortalMessage first = thread.get(0);
        PortalMessage reply = new PortalMessage();
        reply.setThreadKey(threadId);
        reply.setUserName(first.getUserName());
        reply.setUserEmail(first.getUserEmail());
        reply.setUserPhone(first.getUserPhone());
        reply.setSubject(first.getSubject());
        reply.setBody(text);
        reply.setSenderType("ADMIN");
        reply.setSenderName(admin.getFullName());
        reply.setRead(true);
        reply.setAssignedTo(admin.getUsername());
        messageRepository.save(reply);

        if (first.getUserEmail() != null && !first.getUserEmail().isBlank()) {
            emailService.sendUserEmail(first.getUserEmail(), "Reply from BOX OF ART - " + first.getSubject(),
                    text + "\n\n---\nBOX OF ART | Create. Market. Grow.");
        }
        logActivity(admin.getFullName(), admin.getRole(), "MESSAGE_REPLIED", "MESSAGE", threadId,
                "Reply delivered to website user" + (first.getUserEmail() == null || first.getUserEmail().isBlank() ? "" : " at " + first.getUserEmail()));
        return ResponseEntity.ok(Map.of("ok", true, "id", reply.getId()));
    }

    @GetMapping("/admin/activity")
    public ResponseEntity<?> activity(HttpServletRequest request) {
        if (currentAdmin(request) == null) return unauthorized();
        return ResponseEntity.ok(activityRepository.findTop50ByOrderByIdDesc());
    }

    // ---------------- Helpers ----------------
    private void establishSpringSession(PortalAdminUser admin, HttpSession session) {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(
                admin.getRole() == null || admin.getRole().startsWith("ROLE_")
                        ? admin.getRole() : "ROLE_" + admin.getRole()));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                admin.getUsername(), "portal-session", authorities);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }

    private PortalAdminUser currentAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("portalAdminId") == null) return null;
        Object id = session.getAttribute("portalAdminId");
        try {
            return adminRepository.findById(((Number) id).longValue()).orElse(null);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private Map<String, Object> sessionUser(PortalAdminUser admin) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("authenticated", true);
        out.put("id", admin.getId());
        out.put("username", admin.getUsername());
        out.put("fullName", admin.getFullName());
        out.put("role", admin.getRole());
        out.put("canReply", canManageMessages(admin));
        return out;
    }

    private boolean canManageMessages(PortalAdminUser admin) {
        String role = admin.getRole() == null ? "" : admin.getRole().toUpperCase(Locale.ROOT);
        return role.contains("MARKETING") || role.contains("CEO");
    }

    private ResponseEntity<Map<String, Object>> unauthorized() {
        return ResponseEntity.status(401).body(Map.of("ok", false, "message", "Authentication required."));
    }

    private ResponseEntity<Map<String, Object>> forbidden(String message) {
        return ResponseEntity.status(403).body(Map.of("ok", false, "message", message));
    }

    private void logActivity(String actor, String role, String action, String resourceType, String resourceId, String details) {
        activityRepository.save(new PortalActivityLog(actor, role, action, resourceType, resourceId, details));
    }

    private long countContent(String kind) {
        return contentRepository.findByContentKindAndActiveTrueOrderById(kind).size();
    }

    private String str(Map<String, Object> body, String key, String fallback) {
        Object v = body.get(key);
        return v == null || String.valueOf(v).isBlank() ? fallback : String.valueOf(v).trim();
    }

    private BigDecimal toDecimal(Object value) {
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try {
            return new BigDecimal(String.valueOf(value == null ? "0" : value));
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private Object parse(String json) {
        try { return mapper.readValue(json, new TypeReference<Object>() {}); }
        catch (Exception ex) { return Map.of(); }
    }

    private String write(Object value) {
        try { return mapper.writeValueAsString(value); }
        catch (Exception ex) { return "{}"; }
    }
}
