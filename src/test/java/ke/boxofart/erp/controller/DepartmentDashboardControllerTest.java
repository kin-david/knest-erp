package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.dto.DepartmentPasswordChangeRequest;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.service.DepartmentAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class DepartmentDashboardControllerTest {

    @Test
    void preventsNonIctDepartmentsFromUsingIctPasswordChange() {
        Department finance = new Department("Finance Department", "FIN", "HOD", "hod@example.com");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findById(12L)).thenReturn(Optional.of(finance));
        DepartmentAuthService authService = mock(DepartmentAuthService.class);
        DepartmentDashboardController controller = new DepartmentDashboardController(departments, authService);

        DepartmentPasswordChangeRequest request = new DepartmentPasswordChangeRequest();
        request.setCurrentPassword("current-password");
        request.setNewPassword("new-password");
        request.setConfirmPassword("new-password");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "passwordChangeRequest");
        HttpSession session = new MockHttpSession();
        session.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, 12L);
        HttpServletRequest httpRequest = new MockHttpServletRequest();
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        String view = controller.changeDepartmentPassword(
                request, bindingResult, httpRequest, session, redirectAttributes);

        assertEquals("redirect:/departments/finance-department/dashboard#password-change", view);
        verifyNoInteractions(authService);
    }

    @Test
    void redirectsToCanonicalDepartmentSlugWhenUrlSlugMismatchesSessionDepartment() {
        Department finance = new Department("Finance Department", "FIN", "Dr. Peter Kamau", "hod.finance@boxofart.ac.ke");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findById(2L)).thenReturn(Optional.of(finance));
        DepartmentDashboardController controller = new DepartmentDashboardController(departments, mock(DepartmentAuthService.class));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, 2L);
        session.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME, "Finance Department");
        Model model = new ExtendedModelMap();

        String view = controller.showDepartmentDashboard("ict-department", model, session);

        assertEquals("redirect:/departments/finance-department/dashboard", view);
    }

    @Test
    void routesEachDepartmentToItsSpecificDashboardTemplate() {
        Map<String, Department> bySlug = Map.of(
                "ict-department", new Department("ICT Department", "ICT", "HOD", "ict@boxofart.ac.ke"),
                "finance-department", new Department("Finance Department", "FIN", "HOD", "fin@boxofart.ac.ke"),
                "research-and-strategy-department", new Department("Research and Strategy Department", "RSD", "HOD", "rsd@boxofart.ac.ke"),
                "supply-chain-department", new Department("Supply Chain Department", "SCD", "HOD", "scd@boxofart.ac.ke"),
                "human-resource-department", new Department("Human Resource Department", "HRD", "HOD", "hrd@boxofart.ac.ke"),
                "marketing-department", new Department("Marketing Department", "MKT", "HOD", "mkt@boxofart.ac.ke"),
                "corporation-secretary-and-legal-department", new Department("Corporation Secretary and Legal Department", "CSL", "HOD", "csl@boxofart.ac.ke"),
                "fund-management-department", new Department("Fund Management Department", "FMD", "HOD", "fmd@boxofart.ac.ke")
        );
        Map<String, String> expectedViews = Map.of(
                "ict-department", "department/ict-dashboard",
                "finance-department", "department/finance-dashboard",
                "research-and-strategy-department", "department/research-dashboard",
                "supply-chain-department", "department/supply-chain-dashboard",
                "human-resource-department", "department/hr-dashboard",
                "marketing-department", "department/marketing-dashboard",
                "corporation-secretary-and-legal-department", "department/legal-dashboard",
                "fund-management-department", "department/investment-dashboard"
        );

        long id = 1L;
        for (Map.Entry<String, Department> entry : bySlug.entrySet()) {
            DepartmentRepository departments = mock(DepartmentRepository.class);
            when(departments.findById(id)).thenReturn(Optional.of(entry.getValue()));
            DepartmentDashboardController controller = new DepartmentDashboardController(departments, mock(DepartmentAuthService.class));

            MockHttpSession session = new MockHttpSession();
            session.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, id);
            session.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME, entry.getValue().getName());

            String view = controller.showDepartmentDashboard(entry.getKey(), new ExtendedModelMap(), session);

            assertEquals(expectedViews.get(entry.getKey()), view);
            id++;
        }
    }
}
