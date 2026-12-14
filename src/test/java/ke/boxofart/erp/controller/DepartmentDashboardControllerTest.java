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
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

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
}
