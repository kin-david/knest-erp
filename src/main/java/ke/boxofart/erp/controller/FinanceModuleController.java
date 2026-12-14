package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.FinanceModuleService;
import ke.boxofart.erp.service.FinanceModuleService.ModuleItem;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Protected API for the Finance Department's operational dashboard modules
 * (Imprest, PSV, Invoices, Payroll, and Budget).
 */
@RestController
@RequestMapping("/departments/finance/modules")
public class FinanceModuleController {

    private final DepartmentRepository departmentRepository;
    private final FinanceModuleService financeModuleService;

    public FinanceModuleController(DepartmentRepository departmentRepository,
                                   FinanceModuleService financeModuleService) {
        this.departmentRepository = departmentRepository;
        this.financeModuleService = financeModuleService;
    }

    public record CreateModuleItemRequest(
            String title,
            String party,
            String category,
            String date,
            long amountKes,
            long secondaryAmountKes
    ) {
    }

    public record UpdateStatusRequest(String status) {
    }

    @GetMapping("/{module}")
    public ResponseEntity<Map<String, Object>> getModule(@PathVariable("module") String module,
                                                         HttpSession session) {
        if (!isFinanceSession(session)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access restricted to the authenticated Finance Department."));
        }
        if (!financeModuleService.isSupportedModule(module)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown finance module."));
        }
        return ResponseEntity.ok(financeModuleService.getModuleSnapshot(module));
    }

    @PostMapping("/{module}")
    public ResponseEntity<Map<String, Object>> createModuleItem(@PathVariable("module") String module,
                                                                @RequestBody CreateModuleItemRequest request,
                                                                HttpSession session) {
        if (!isFinanceSession(session)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access restricted to the authenticated Finance Department."));
        }
        if (!financeModuleService.isSupportedModule(module)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown finance module."));
        }
        try {
            ModuleItem created = financeModuleService.createItem(
                    module,
                    request.title(),
                    request.party(),
                    request.category(),
                    request.date(),
                    request.amountKes(),
                    request.secondaryAmountKes()
            );
            Map<String, Object> response = financeModuleService.getModuleSnapshot(module);
            response.put("created", created);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PatchMapping("/{module}/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable("module") String module,
                                                            @PathVariable("id") String id,
                                                            @RequestBody UpdateStatusRequest request,
                                                            HttpSession session) {
        if (!isFinanceSession(session)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access restricted to the authenticated Finance Department."));
        }
        if (!financeModuleService.isSupportedModule(module)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown finance module."));
        }
        Optional<ModuleItem> updated = financeModuleService.updateStatus(
                module, id, request != null ? request.status() : null);
        if (updated.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Record not found or invalid status."));
        }
        return ResponseEntity.ok(financeModuleService.getModuleSnapshot(module));
    }

    private boolean isFinanceSession(HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);
        if (deptId == null) {
            return false;
        }
        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(deptId));
        if (deptOpt.isEmpty()) {
            return false;
        }
        Department dept = deptOpt.get();
        return "FIN".equalsIgnoreCase(dept.getCode())
                || "Finance Department".equalsIgnoreCase(dept.getName());
    }
}
