package ke.boxofart.erp.controller;

import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.service.DepartmentAuthService;
import ke.boxofart.erp.service.DepartmentModuleService;
import ke.boxofart.erp.service.DepartmentModuleService.RecordItem;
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
 * Protected API providing interactive module operations for all departmental dashboards.
 * Every request is scoped strictly to the authenticated department in the HTTP session.
 */
@RestController
@RequestMapping("/departments/api/modules")
public class DepartmentModuleController {

    private final DepartmentRepository departmentRepository;
    private final DepartmentModuleService moduleService;

    public DepartmentModuleController(DepartmentRepository departmentRepository,
                                      DepartmentModuleService moduleService) {
        this.departmentRepository = departmentRepository;
        this.moduleService = moduleService;
    }

    public record CreateRecordRequest(
            String title,
            String owner,
            String category,
            String date,
            String metric
    ) {
    }

    public record UpdateRecordStatusRequest(String status) {
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listAvailableModules(HttpSession session) {
        Optional<Department> deptOpt = resolveAuthenticatedDepartment(session);
        if (deptOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Department authentication required."));
        }
        Department dept = deptOpt.get();
        return ResponseEntity.ok(Map.of(
                "departmentCode", moduleService.normalizeDeptCode(dept.getCode()),
                "departmentName", dept.getName(),
                "modules", moduleService.getModulesForDepartment(dept.getCode())
        ));
    }

    @GetMapping("/{module}")
    public ResponseEntity<Map<String, Object>> getModule(@PathVariable("module") String module,
                                                         HttpSession session) {
        Optional<Department> deptOpt = resolveAuthenticatedDepartment(session);
        if (deptOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Department authentication required."));
        }
        String deptCode = deptOpt.get().getCode();
        if (moduleService.getDefinition(deptCode, module).isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown module for this department."));
        }
        return ResponseEntity.ok(moduleService.getSnapshot(deptCode, module));
    }

    @PostMapping("/{module}")
    public ResponseEntity<Map<String, Object>> createItem(@PathVariable("module") String module,
                                                          @RequestBody CreateRecordRequest request,
                                                          HttpSession session) {
        Optional<Department> deptOpt = resolveAuthenticatedDepartment(session);
        if (deptOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Department authentication required."));
        }
        String deptCode = deptOpt.get().getCode();
        try {
            RecordItem created = moduleService.createItem(
                    deptCode,
                    module,
                    request.title(),
                    request.owner(),
                    request.category(),
                    request.date(),
                    request.metric()
            );
            Map<String, Object> response = moduleService.getSnapshot(deptCode, module);
            response.put("created", created);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PatchMapping("/{module}/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable("module") String module,
                                                            @PathVariable("id") String id,
                                                            @RequestBody UpdateRecordStatusRequest request,
                                                            HttpSession session) {
        Optional<Department> deptOpt = resolveAuthenticatedDepartment(session);
        if (deptOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Department authentication required."));
        }
        String deptCode = deptOpt.get().getCode();
        if (moduleService.getDefinition(deptCode, module).isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown module for this department."));
        }
        Optional<RecordItem> updated = moduleService.updateStatus(
                deptCode, module, id, request != null ? request.status() : null);
        if (updated.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Record not found or invalid status."));
        }
        return ResponseEntity.ok(moduleService.getSnapshot(deptCode, module));
    }

    private Optional<Department> resolveAuthenticatedDepartment(HttpSession session) {
        Long deptId = (Long) session.getAttribute(DepartmentAuthService.SESSION_AUTHENTICATED_DEPT_ID);
        if (deptId == null) {
            return Optional.empty();
        }
        return departmentRepository.findById(Objects.requireNonNull(deptId));
    }
}
