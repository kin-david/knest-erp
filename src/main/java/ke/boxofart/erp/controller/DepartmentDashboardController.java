package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import ke.boxofart.erp.dto.DepartmentPasswordChangeRequest;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.DepartmentAuthService.PasswordChangeResult;
import ke.boxofart.erp.util.DepartmentSlugResolver;
import ke.boxofart.erp.util.EmailMasker;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

@Controller
@RequestMapping("/departments")
public class DepartmentDashboardController {

    private final DepartmentRepository departmentRepository;
    private final DepartmentAuthService departmentAuthService;

    public DepartmentDashboardController(DepartmentRepository departmentRepository,
                                         DepartmentAuthService departmentAuthService) {
        this.departmentRepository = departmentRepository;
        this.departmentAuthService = departmentAuthService;
    }

    @GetMapping
    public String index(HttpSession session) {
        String deptName = (String) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME);
        if (deptName == null) {
            return "redirect:/auth/login";
        }
        return "redirect:" + DepartmentSlugResolver.dashboardPath(deptName);
    }

    @GetMapping("/{deptSlug}/dashboard")
    public String showDepartmentDashboard(@PathVariable("deptSlug") String deptSlug,
                                          Model model,
                                          HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);
        String authDeptName = (String) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME);

        if (deptId == null || authDeptName == null) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }

        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(deptId));
        if (deptOpt.isEmpty()) {
            return "redirect:/auth/login?error=InvalidSession";
        }

        Department department = deptOpt.get();
        String expectedSlug = DepartmentSlugResolver.toSlug(department.getName());
        if (!expectedSlug.equals(deptSlug)) {
            return "redirect:" + DepartmentSlugResolver.dashboardPath(department.getName());
        }

        String signedInAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"));

        model.addAttribute("department", department);
        model.addAttribute("maskedHodEmail", EmailMasker.mask(department.getHodEmail()));
        model.addAttribute("signedInAt", signedInAt);

        String departmentCode = department.getCode() == null ? "" : department.getCode().trim();
        String departmentName = department.getName() == null ? "" : department.getName().trim().toLowerCase();

        if ("FIN".equalsIgnoreCase(departmentCode)) {
            return "department/finance-dashboard";
        }
        if ("ICT".equalsIgnoreCase(departmentCode)
                || departmentName.contains("ict")
                || departmentName.contains("computing")) {
            return "department/ict-dashboard";
        }
        if ("HRD".equalsIgnoreCase(departmentCode)
                || "HR".equalsIgnoreCase(departmentCode)
                || departmentName.contains("human resource")) {
            return "department/hr-dashboard";
        }
        if ("RSD".equalsIgnoreCase(departmentCode)
                || departmentName.contains("research")) {
            return "department/research-dashboard";
        }
        if ("SCD".equalsIgnoreCase(departmentCode)
                || departmentName.contains("supply chain")
                || departmentName.contains("procurement")) {
            return "department/supply-chain-dashboard";
        }
        if ("MKT".equalsIgnoreCase(departmentCode)
                || departmentName.contains("marketing")) {
            return "department/marketing-dashboard";
        }
        if ("CSL".equalsIgnoreCase(departmentCode)
                || departmentName.contains("legal")) {
            return "department/legal-dashboard";
        }
        if ("FMD".equalsIgnoreCase(departmentCode)
                || "INV".equalsIgnoreCase(departmentCode)
                || departmentName.contains("fund management")
                || departmentName.contains("investment")) {
            return "department/investment-dashboard";
        }
        return "department/dashboard";
    }

    @PostMapping("/password/change")
    public String changeDepartmentPassword(
            @Valid @ModelAttribute("passwordChangeRequest") DepartmentPasswordChangeRequest passwordChangeRequest,
            BindingResult bindingResult,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);
        if (deptId == null) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }

        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(deptId));
        if (deptOpt.isEmpty()) {
            return "redirect:/auth/login?error=InvalidSession";
        }

        Department department = deptOpt.get();
        String dashboardUrl = "redirect:" + DepartmentSlugResolver.dashboardPath(department.getName()) + "#password-change";
        if (!"ICT".equalsIgnoreCase(department.getCode())) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Password changes from this dashboard are available only to ICT department accounts.");
            return dashboardUrl;
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Enter your current password and a new password of at least 8 characters.");
            return dashboardUrl;
        }

        if (!passwordChangeRequest.getNewPassword().equals(passwordChangeRequest.getConfirmPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "New password and confirmation do not match.");
            return dashboardUrl;
        }

        PasswordChangeResult result = departmentAuthService.changeDepartmentPassword(
                deptId,
                passwordChangeRequest.getCurrentPassword(),
                passwordChangeRequest.getNewPassword(),
                request);

        if (result == PasswordChangeResult.SUCCESS) {
            redirectAttributes.addFlashAttribute("successMessage", "Your ICT department password was changed successfully.");
        } else if (result == PasswordChangeResult.INVALID_CURRENT_PASSWORD) {
            redirectAttributes.addFlashAttribute("errorMessage", "Current password is incorrect.");
        } else if (result == PasswordChangeResult.CREDENTIALS_NOT_PROVISIONED) {
            redirectAttributes.addFlashAttribute("errorMessage", "ICT password credentials are not provisioned. Contact the system administrator.");
        } else if (result == PasswordChangeResult.ACCOUNT_LOCKED) {
            redirectAttributes.addFlashAttribute("errorMessage", "The ICT account is locked. Contact the system administrator.");
        } else {
            return "redirect:/auth/login?error=InvalidSession";
        }

        return dashboardUrl;
    }
}

