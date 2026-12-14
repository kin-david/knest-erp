package ke.boxofart.erp.controller;

import ke.boxofart.erp.dto.DepartmentLoginRequest;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.service.DepartmentAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerTest {

    @SuppressWarnings("null")
    @Test
    void prefillsResolvedDepartmentNameFromSlugQueryParam() {
        DepartmentAuthService authService = mock(DepartmentAuthService.class);
        when(authService.resolveDepartmentName("finance-department"))
                .thenReturn(Optional.of("Finance Department"));
        AuthController controller = new AuthController(authService);
        Model model = new ExtendedModelMap();

        String view = controller.showLoginForm("finance-department", null, null, model);

        assertEquals("auth/login", view);
        assertEquals(Boolean.TRUE, model.getAttribute("isFinanceLogin"));
        DepartmentLoginRequest loginRequest = Objects.requireNonNull(
                (DepartmentLoginRequest) model.getAttribute("loginRequest"));
        assertEquals("Finance Department", loginRequest.getDepartmentName());
    }

    @Test
    void showsValidationErrorAndKeepsFinanceHeadingWhenCredentialsMissing() {
        DepartmentAuthService authService = mock(DepartmentAuthService.class);
        when(authService.resolveDepartmentName("Finance Department"))
                .thenReturn(Optional.of("Finance Department"));
        AuthController controller = new AuthController(authService);

        DepartmentLoginRequest request = new DepartmentLoginRequest("Finance Department", "");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "loginRequest");
        bindingResult.addError(new FieldError("loginRequest", "password", "Password is required"));
        Model model = new ExtendedModelMap();

        String view = controller.processLogin(
                request, bindingResult, new MockHttpServletRequest(), new RedirectAttributesModelMap(), model);

        assertEquals("auth/login", view);
        assertEquals(Boolean.TRUE, model.getAttribute("isFinanceLogin"));
        assertTrue(model.containsAttribute("errorMessage"));
    }

    @Test
    void redirectsToFinanceDashboardAfterSuccessfulAuthentication() {
        DepartmentAuthService authService = mock(DepartmentAuthService.class);
        Department finance = new Department("Finance Department", "FIN", "Dr. Peter Kamau", "hod.finance@boxofart.ac.ke");
        MockHttpServletRequest httpRequest = new MockHttpServletRequest();
        when(authService.login("Finance Department", "valid-secret", httpRequest))
                .thenReturn(new DepartmentAuthService.LoginResult(
                        DepartmentAuthService.LoginResultType.SUCCESS_DIRECT, "Login successful.", finance));

        AuthController controller = new AuthController(authService);
        DepartmentLoginRequest request = new DepartmentLoginRequest("Finance Department", "valid-secret");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "loginRequest");

        String view = controller.processLogin(
                request, bindingResult, httpRequest, new RedirectAttributesModelMap(), new ExtendedModelMap());

        assertEquals("redirect:/departments/finance-department/dashboard", view);
    }

    @Test
    void exposesAuthenticatedDepartmentDashboardUrlInSessionEndpoint() {
        AuthController controller = new AuthController(mock(DepartmentAuthService.class));

        MockHttpSession anonymous = new MockHttpSession();
        assertEquals(Map.of("authenticated", false), controller.sessionStatus(anonymous));

        MockHttpSession authenticated = new MockHttpSession();
        authenticated.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, 4L);
        authenticated.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_NAME, "Fund Management Department");

        Map<String, Object> status = controller.sessionStatus(authenticated);
        assertEquals(true, status.get("authenticated"));
        assertEquals("Fund Management Department", status.get("departmentName"));
        assertEquals("/departments/fund-management-department/dashboard", status.get("dashboardUrl"));
    }
}
