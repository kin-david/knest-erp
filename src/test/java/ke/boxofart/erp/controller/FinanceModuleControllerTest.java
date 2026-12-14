package ke.boxofart.erp.controller;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.FinanceModuleService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FinanceModuleControllerTest {

    @Test
    void rejectsUnauthenticatedAndNonFinanceSessions() {
        Department ict = new Department("ICT Department", "ICT", "Eng. Jane Mwende", "hod.ict@boxofart.ac.ke");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findById(1L)).thenReturn(Optional.of(ict));

        FinanceModuleController controller = new FinanceModuleController(departments, new FinanceModuleService());

        ResponseEntity<Map<String, Object>> unauth = controller.getModule("imprest", new MockHttpSession());
        assertEquals(HttpStatus.FORBIDDEN, unauth.getStatusCode());

        MockHttpSession ictSession = new MockHttpSession();
        ictSession.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, 1L);
        ResponseEntity<Map<String, Object>> ictResp = controller.getModule("imprest", ictSession);
        assertEquals(HttpStatus.FORBIDDEN, ictResp.getStatusCode());
    }

    @Test
    void allowsFinanceSessionToReadCreateAndUpdateAllFiveModules() {
        Department finance = new Department("Finance Department", "FIN", "Dr. Peter Kamau", "hod.finance@boxofart.ac.ke");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findById(2L)).thenReturn(Optional.of(finance));

        FinanceModuleController controller = new FinanceModuleController(departments, new FinanceModuleService());
        MockHttpSession financeSession = new MockHttpSession();
        financeSession.setAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID, 2L);

        for (String module : List.of("imprest", "psv", "invoices", "payroll", "budget")) {
            ResponseEntity<Map<String, Object>> resp = controller.getModule(module, financeSession);
            assertEquals(HttpStatus.OK, resp.getStatusCode());
            Map<String, Object> body = Objects.requireNonNull(resp.getBody());
            assertEquals(module, body.get("module"));
        }

        ResponseEntity<Map<String, Object>> created = controller.createModuleItem(
                "payroll",
                new FinanceModuleController.CreateModuleItemRequest(
                        "May 2026 Finance Payroll",
                        "Finance Unit",
                        "Monthly Run",
                        "2026-05-01",
                        950_000,
                        190_000
                ),
                financeSession
        );
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        Map<String, Object> createdBody = Objects.requireNonNull(created.getBody());
        FinanceModuleService.ModuleItem item = (FinanceModuleService.ModuleItem) createdBody.get("created");
        assertNotNull(item);

        ResponseEntity<Map<String, Object>> updated = controller.updateStatus(
                "payroll",
                Objects.requireNonNull(item).id(),
                new FinanceModuleController.UpdateStatusRequest("Approved"),
                financeSession
        );
        assertEquals(HttpStatus.OK, updated.getStatusCode());
    }
}
