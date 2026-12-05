package ke.knest.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import ke.knest.erp.dto.DepartmentLoginRequest;
import ke.knest.erp.dto.OtpVerificationRequest;
import ke.knest.erp.entity.Department;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.service.DepartmentAuthService;
import ke.knest.erp.service.DepartmentAuthService.LoginResult;
import ke.knest.erp.service.OtpService;
import ke.knest.erp.service.OtpService.ResendStatus;
import ke.knest.erp.service.OtpService.VerificationStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;
import java.util.Optional;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final DepartmentAuthService departmentAuthService;
    private final OtpService otpService;
    private final DepartmentRepository departmentRepository;

    public AuthController(DepartmentAuthService departmentAuthService,
                          OtpService otpService,
                          DepartmentRepository departmentRepository) {
        this.departmentAuthService = departmentAuthService;
        this.otpService = otpService;
        this.departmentRepository = departmentRepository;
    }

    /**
     * Renders the Department Login page.
     * Supports ?dept=Finance prefill query parameter when arriving from department links.
     */
    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "dept", required = false) String dept,
                                @RequestParam(value = "error", required = false) String error,
                                @RequestParam(value = "logout", required = false) String logout,
                                Model model,
                                HttpSession session) {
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

            case OTP_REQUIRED:
                redirectAttributes.addFlashAttribute("infoMessage", "Weekly security verification required. A 6-digit code has been sent to your Head of Department.");
                return "redirect:/auth/verify-otp";

            case ACCOUNT_LOCKED:
            case DEPARTMENT_NOT_FOUND:
            case DEPARTMENT_INACTIVE:
            case INVALID_CREDENTIALS:
            default:
                model.addAttribute("errorMessage", result.getMessage());
                return "auth/login";
        }
    }

    /**
     * Renders the OTP Verification page.
     */
    @GetMapping("/verify-otp")
    public String showOtpForm(@RequestParam(value = "warn", required = false) String warn,
                              Model model,
                              HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_ID);
        String deptName = (String) session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_NAME);
        String maskedEmail = (String) session.getAttribute(DepartmentAuthService.SESSION_PENDING_HOD_MASKED_EMAIL);

        // Prevent direct URL access if there is no pending login
        if (deptId == null || deptName == null) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }

        model.addAttribute("otpRequest", new OtpVerificationRequest());
        model.addAttribute("departmentName", deptName);
        model.addAttribute("maskedEmail", maskedEmail);

        if ("OtpRequired".equalsIgnoreCase(warn)) {
            model.addAttribute("warningMessage", "Weekly OTP verification must be completed before accessing the departmental dashboard.");
        }

        return "auth/verify-otp";
    }

    /**
     * Validates the 6-digit OTP submission.
     */
    @PostMapping("/verify-otp")
    public String verifyOtp(@Valid @ModelAttribute("otpRequest") OtpVerificationRequest otpRequest,
                            BindingResult bindingResult,
                            HttpServletRequest request,
                            RedirectAttributes redirectAttributes,
                            Model model,
                            HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_ID);
        String deptName = (String) session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_NAME);
        String maskedEmail = (String) session.getAttribute(DepartmentAuthService.SESSION_PENDING_HOD_MASKED_EMAIL);

        if (deptId == null || deptName == null) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }

        model.addAttribute("departmentName", deptName);
        model.addAttribute("maskedEmail", maskedEmail);

        if (bindingResult.hasErrors()) {
            return "auth/verify-otp";
        }

        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(deptId));
        if (deptOpt.isEmpty()) {
            return "redirect:/auth/login?error=InvalidSession";
        }

        Department department = deptOpt.get();
        VerificationStatus status = otpService.verifyOtp(department, otpRequest.getOtpCode(), request);

        if (status.isSuccess()) {
            departmentAuthService.grantDepartmentAuthentication(session, department);
            redirectAttributes.addFlashAttribute("successMessage", "Weekly verification confirmed. Access granted to " + department.getName() + " dashboard.");
            return "redirect:/departments/" + encodeDeptName(department.getName()) + "/dashboard";
        } else {
            model.addAttribute("errorMessage", status.getMessage());
            model.addAttribute("isExpired", status.getResult() == OtpService.OtpVerificationResult.EXPIRED);
            model.addAttribute("isLocked", status.getResult() == OtpService.OtpVerificationResult.MAX_ATTEMPTS_EXCEEDED);
            return "auth/verify-otp";
        }
    }

    /**
     * Resends OTP code to the Head of Department email with rate-limiting.
     */
    @PostMapping("/resend-otp")
    public String resendOtp(HttpServletRequest request,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_PENDING_DEPT_ID);
        if (deptId == null) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }

        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(deptId));
        if (deptOpt.isEmpty()) {
            return "redirect:/auth/login?error=InvalidSession";
        }

        Department department = deptOpt.get();
        ResendStatus status = otpService.resendOtp(department, request);

        if (status.isSuccess()) {
            redirectAttributes.addFlashAttribute("successMessage", status.getMessage());
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", status.getMessage());
        }

        return "redirect:/auth/verify-otp";
    }

    private String encodeDeptName(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }
}

