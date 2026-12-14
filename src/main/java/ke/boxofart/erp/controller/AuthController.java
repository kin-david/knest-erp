package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import ke.boxofart.erp.dto.DepartmentLoginRequest;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.DepartmentAuthService.LoginResult;
import ke.boxofart.erp.util.DepartmentSlugResolver;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final DepartmentAuthService departmentAuthService;

    public AuthController(DepartmentAuthService departmentAuthService) {
        this.departmentAuthService = departmentAuthService;
    }

    /**
     * Renders the Department Login page.
     * Supports ?dept=Finance prefill query parameter when arriving from department links.
     */
    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "dept", required = false) String dept,
                                @RequestParam(value = "error", required = false) String error,
                                @RequestParam(value = "logout", required = false) String logout,
                                Model model) {
        DepartmentLoginRequest request = new DepartmentLoginRequest();
        if (dept != null && !dept.trim().isEmpty()) {
            String resolvedName = departmentAuthService.resolveDepartmentName(dept).orElse(dept.trim());
            request.setDepartmentName(resolvedName);
        }
        model.addAttribute("loginRequest", request);
        populateLoginContext(model, request.getDepartmentName());

        if (error != null) {
            if ("SessionExpired".equalsIgnoreCase(error)) {
                model.addAttribute("errorMessage", "Your session has expired. Please sign in again.");
            } else if ("AuthenticationRequired".equalsIgnoreCase(error)) {
                model.addAttribute("errorMessage", "Please sign in to access the department dashboard.");
            } else {
                model.addAttribute("errorMessage", "Authentication failed. Please verify your credentials.");
            }
        }

        if (logout != null) {
            model.addAttribute("successMessage", "You have been safely signed out.");
        }

        return "auth/login";
    }

    /**
     * Exposes the current CSRF token as JSON. The static landing page's login
     * modal submits directly to /auth/login, so it needs the token for the
     * form to pass Spring Security's CSRF protection.
     */
    @GetMapping("/csrf")
    @ResponseBody
    public Map<String, String> csrfToken(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return Map.of("token", token != null ? token.getToken() : "");
    }

    /**
     * Exposes the active department session (if any) so the static landing page
     * can route authenticated users directly to their department dashboard.
     */
    @GetMapping("/session")
    @ResponseBody
    public Map<String, Object> sessionStatus(HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);
        String deptName = (String) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME);
        if (deptId == null || deptName == null || deptName.isBlank()) {
            return Map.of("authenticated", false);
        }
        return Map.of(
                "authenticated", true,
                "departmentName", deptName,
                "dashboardUrl", DepartmentSlugResolver.dashboardPath(deptName)
        );
    }

    /**
     * Processes Department Login submission.
     */
    @PostMapping("/login")
    public String processLogin(@Valid @ModelAttribute("loginRequest") DepartmentLoginRequest loginRequest,
                               BindingResult bindingResult,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        if (bindingResult.hasErrors()) {
            populateLoginContext(model, loginRequest.getDepartmentName());
            model.addAttribute("errorMessage", "Please enter both your department username and password.");
            return "auth/login";
        }

        LoginResult result = departmentAuthService.login(
                loginRequest.getDepartmentName(),
                loginRequest.getPassword(),
                request
        );

        switch (result.getType()) {
            case SUCCESS_DIRECT:
                redirectAttributes.addFlashAttribute("successMessage", "Welcome to " + result.getDepartment().getName() + " Dashboard.");
                return "redirect:" + DepartmentSlugResolver.dashboardPath(result.getDepartment().getName());

            case ACCOUNT_LOCKED:
            case DEPARTMENT_NOT_FOUND:
            case DEPARTMENT_INACTIVE:
            case INVALID_CREDENTIALS:
            default:
                populateLoginContext(model, loginRequest.getDepartmentName());
                model.addAttribute("errorMessage", result.getMessage());
                return "auth/login";
        }
    }

    private void populateLoginContext(Model model, String departmentName) {
        String resolvedName = departmentName != null
                ? departmentAuthService.resolveDepartmentName(departmentName).orElse(departmentName.trim())
                : "";
        boolean isFinance = "Finance Department".equalsIgnoreCase(resolvedName);
        model.addAttribute("isFinanceLogin", isFinance);
    }
}

