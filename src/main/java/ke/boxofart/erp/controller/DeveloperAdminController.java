package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import ke.boxofart.erp.dto.DeveloperLoginRequest;
import ke.boxofart.erp.dto.PasswordResetRequest;
import ke.boxofart.erp.entity.Developer;
import ke.boxofart.erp.repository.AuthAuditLogRepository;
import ke.boxofart.erp.repository.PasswordResetLogRepository;
import ke.boxofart.erp.service.AuditLogService;
import ke.boxofart.erp.service.DeveloperService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.Optional;

@Controller
@RequestMapping("/developer")
public class DeveloperAdminController {

    private static final String SESSION_DEV_USERNAME = "DEV_AUTH_USERNAME";

    private final DeveloperService developerService;
    private final AuthAuditLogRepository auditLogRepository;
    private final PasswordResetLogRepository passwordResetLogRepository;
    private final AuditLogService auditLogService;

    public DeveloperAdminController(DeveloperService developerService,
                                    AuthAuditLogRepository auditLogRepository,
                                    PasswordResetLogRepository passwordResetLogRepository,
                                    AuditLogService auditLogService) {
        this.developerService = developerService;
        this.auditLogRepository = auditLogRepository;
        this.passwordResetLogRepository = passwordResetLogRepository;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/login")
    public String showLoginForm(Model model) {
        model.addAttribute("loginRequest", new DeveloperLoginRequest());
        return "developer/login";
    }

    @PostMapping("/login")
    public String processLogin(@Valid @ModelAttribute("loginRequest") DeveloperLoginRequest request,
                               BindingResult bindingResult,
                               HttpServletRequest httpRequest,
                               HttpSession session,
                               Model model) {
        if (bindingResult.hasErrors()) {
            return "developer/login";
        }

        Optional<Developer> devOpt = developerService.authenticate(request.getUsername(), request.getPassword());
        if (devOpt.isEmpty()) {
            auditLogService.recordEvent(null, request.getUsername(), "DEVELOPER_LOGIN_FAIL", "FAIL", httpRequest, "Invalid developer credentials");
            model.addAttribute("errorMessage", "Invalid developer username or access key.");
            return "developer/login";
        }

        Developer dev = devOpt.get();
        session.setAttribute(SESSION_DEV_USERNAME, dev.getUsername());

        // Set Spring Security context with ROLE_DEVELOPER and persist it for subsequent requests
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                dev.getUsername(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_DEVELOPER"))
        );
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);

        auditLogService.recordEvent(null, dev.getUsername(), "DEVELOPER_LOGIN_SUCCESS", "SUCCESS", httpRequest, "Developer session started");
        return "redirect:/developer/dashboard";
    }

    @GetMapping("/dashboard")
    public String showDashboard(Model model, HttpSession session) {
        String devUser = (String) session.getAttribute(SESSION_DEV_USERNAME);
        if (devUser == null) {
            return "redirect:/developer/login";
        }

        model.addAttribute("developerUsername", devUser);
        model.addAttribute("departments", developerService.getAllDepartmentSummaries());
        model.addAttribute("resetRequest", new PasswordResetRequest());
        return "developer/dashboard";
    }

    @PostMapping("/departments/{id}/reset-password")
    public String handlePasswordReset(@PathVariable("id") Long departmentId,
                                      @Valid @ModelAttribute("resetRequest") PasswordResetRequest resetRequest,
                                      BindingResult bindingResult,
                                      HttpServletRequest httpRequest,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes) {
        String devUser = (String) session.getAttribute(SESSION_DEV_USERNAME);
        if (devUser == null) {
            return "redirect:/developer/login";
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide a valid new password (minimum 8 characters) and confirmation.");
            return "redirect:/developer/dashboard";
        }

        if (!resetRequest.getNewPassword().equals(resetRequest.getConfirmPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "New password and confirmation do not match.");
            return "redirect:/developer/dashboard";
        }

        boolean success = developerService.resetDepartmentPassword(
                departmentId,
                resetRequest.getNewPassword(),
                devUser,
                resetRequest.getNotes(),
                httpRequest
        );

        if (success) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Password successfully updated. Head of Department has been notified and account is active.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to reset password. Department not found.");
        }

        return "redirect:/developer/dashboard";
    }

    @GetMapping("/audit-logs")
    public String showAuditLogs(Model model, HttpSession session) {
        String devUser = (String) session.getAttribute(SESSION_DEV_USERNAME);
        if (devUser == null) {
            return "redirect:/developer/login";
        }

        model.addAttribute("developerUsername", devUser);
        model.addAttribute("auditLogs", auditLogRepository.findTop50ByOrderByTimestampDesc());
        model.addAttribute("resetLogs", passwordResetLogRepository.findTop20ByOrderByResetAtDesc());
        return "developer/audit-logs";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        SecurityContextHolder.clearContext();
        return "redirect:/developer/login?logout";
    }
}

