package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ke.boxofart.erp.dto.DepartmentLoginRequest;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.DepartmentAuthService.LoginResult;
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
            request.setDepartmentName(dept.trim());
        }
        model.addAttribute("loginRequest", request);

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
     * Processes Department Login submission.
     */
    @PostMapping("/login")
    public String processLogin(@Valid @ModelAttribute("loginRequest") DepartmentLoginRequest loginRequest,
                               BindingResult bindingResult,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        if (bindingResult.hasErrors()) {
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
                return "redirect:/departments/" + encodeDeptName(result.getDepartment().getName()) + "/dashboard";

            case ACCOUNT_LOCKED:
            case DEPARTMENT_NOT_FOUND:
            case DEPARTMENT_INACTIVE:
            case INVALID_CREDENTIALS:
            default:
                model.addAttribute("errorMessage", result.getMessage());
                return "auth/login";
        }
    }

    private String encodeDeptName(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }
}

