package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.util.DepartmentSlugResolver;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Backend entry points for the standalone dashboard filenames that used to live
 * outside the application. These URLs are served by Spring Boot on
 * localhost:8080 and are gated by the authenticated department session before
 * forwarding to the department's live dashboard.
 */
@Controller
public class LegacyDashboardController {

    @GetMapping({
            "/finance-dashboard.html",
            "/ict-dashboard.html",
            "/ICT-dashboard.html",
            "/investment-dashboard.html"
    })
    public String openDashboard(HttpSession session) {
        String departmentName =
                (String) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME);
        if (departmentName == null || departmentName.isBlank()) {
            return "redirect:/auth/login?error=AuthenticationRequired";
        }
        return "redirect:" + DepartmentSlugResolver.dashboardPath(departmentName);
    }
}
