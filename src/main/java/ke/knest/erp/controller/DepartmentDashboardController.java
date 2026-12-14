package ke.knest.erp.controller;

import jakarta.servlet.http.HttpSession;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import ke.knest.erp.repository.DepartmentCredentialRepository;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.service.DepartmentAuthService;
import ke.knest.erp.util.EmailMasker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

@Controller
@RequestMapping("/departments")
public class DepartmentDashboardController {

    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;

    @Value("${knest.security.otp.verification-validity-days:7}")
    private int verificationValidityDays;

    public DepartmentDashboardController(DepartmentRepository departmentRepository,
                                         DepartmentCredentialRepository credentialRepository) {
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
    }

    @GetMapping
    public String index(HttpSession session) {
        String deptName = (String) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME);
        if (deptName == null) {
            return "redirect:/auth/login";
        }
        return "redirect:/departments/" + encodeSlug(deptName) + "/dashboard";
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
        Optional<DepartmentCredential> credOpt = credentialRepository.findByDepartment(department);
        DepartmentCredential cred = credOpt.orElse(null);

        long daysRemaining = (cred != null) ? cred.getDaysUntilNextOtp(verificationValidityDays) : 0L;
        String lastVerifiedStr = (cred != null && cred.getLastOtpVerifiedAt() != null)
                ? cred.getLastOtpVerifiedAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"))
                : "Initial verification session";

        model.addAttribute("department", department);
        model.addAttribute("maskedHodEmail", EmailMasker.mask(department.getHodEmail()));
        model.addAttribute("lastVerifiedDate", lastVerifiedStr);
        model.addAttribute("daysRemaining", daysRemaining);
        model.addAttribute("validityPeriodDays", verificationValidityDays);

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

    private String encodeSlug(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }
}

