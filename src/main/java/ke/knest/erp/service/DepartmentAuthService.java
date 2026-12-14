package ke.knest.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import ke.knest.erp.repository.DepartmentCredentialRepository;
import ke.knest.erp.repository.DepartmentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

@Service
public class DepartmentAuthService {

    public static final String SESSION_AUTHENTICATED_DEPT_ID = "AUTHENTICATED_DEPT_ID";
    public static final String SESSION_AUTHENTICATED_DEPT_NAME = "AUTHENTICATED_DEPT_NAME";

    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Value("${knest.security.max-failed-attempts:5}")
    private int maxFailedLoginAttempts;

    public DepartmentAuthService(DepartmentRepository departmentRepository,
                                 DepartmentCredentialRepository credentialRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public enum LoginResultType {
        SUCCESS_DIRECT,
        INVALID_CREDENTIALS,
        ACCOUNT_LOCKED,
        DEPARTMENT_NOT_FOUND,
        DEPARTMENT_INACTIVE
    }

    public static class LoginResult {
        private final LoginResultType type;
        private final String message;
        private final Department department;

        public LoginResult(LoginResultType type, String message, Department department) {
            this.type = type;
            this.message = message;
            this.department = department;
        }

        public LoginResultType getType() {
            return type;
        }

        public String getMessage() {
            return message;
        }

        public Department getDepartment() {
            return department;
        }
    }

    /**
     * Authenticates a department using its name and password.
     */
    @Transactional
    public LoginResult login(String departmentName, String rawPassword, HttpServletRequest request) {
        Optional<Department> deptOpt = departmentRepository.findByNameIgnoreCase(departmentName.trim());
        if (deptOpt.isEmpty()) {
            auditLogService.recordEvent(departmentName, departmentName, "DEPT_LOGIN_FAIL", "FAIL", request, "Department not found");
            return new LoginResult(LoginResultType.DEPARTMENT_NOT_FOUND, "Invalid department name or credentials.", null);
        }

        Department department = deptOpt.get();
        if (!department.isActive()) {
            auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOGIN_BLOCKED", "BLOCKED", request, "Department is disabled");
            return new LoginResult(LoginResultType.DEPARTMENT_INACTIVE, "This departmental portal is currently disabled. Contact administrator.", department);
        }

        Optional<DepartmentCredential> credOpt = credentialRepository.findByDepartment(department);
        if (credOpt.isEmpty()) {
            auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOGIN_FAIL", "FAIL", request, "No credentials provisioned");
            return new LoginResult(LoginResultType.INVALID_CREDENTIALS, "No credentials provisioned for this department. Contact authorized developer.", department);
        }

        DepartmentCredential credential = credOpt.get();

        // Check if locked
        if (credential.isLocked()) {
            auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOGIN_LOCKED", "LOCKED", request, "Account is locked");
            return new LoginResult(LoginResultType.ACCOUNT_LOCKED, "Department account is locked due to security policy. Contact authorized developer to reset password.", department);
        }

        // Validate password
        if (!passwordEncoder.matches(rawPassword, credential.getPasswordHash())) {
            credential.setFailedLoginAttempts(credential.getFailedLoginAttempts() + 1);
            if (credential.getFailedLoginAttempts() >= maxFailedLoginAttempts) {
                credential.setLocked(true);
                credential.setLockedAt(LocalDateTime.now());
                auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOCKOUT", "LOCKED", request, "Account locked after " + maxFailedLoginAttempts + " failed attempts");
            } else {
                auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOGIN_FAIL", "FAIL", request, "Incorrect password attempt " + credential.getFailedLoginAttempts());
            }
            credentialRepository.save(credential);
            return new LoginResult(LoginResultType.INVALID_CREDENTIALS, "Invalid department name or password.", department);
        }

        // Password is correct, reset failed login attempts counter
        credential.setFailedLoginAttempts(0);
        credentialRepository.save(credential);

        HttpSession session = request.getSession(true);
        grantDepartmentAuthentication(session, department);

        auditLogService.recordEvent(department.getName(), department.getName(), "DEPT_LOGIN_SUCCESS", "SUCCESS", request,
                "Department password verified; direct dashboard access granted.");

        return new LoginResult(LoginResultType.SUCCESS_DIRECT, "Login successful.", department);
    }

    /**
     * Promotes the current session to a fully authenticated department session.
     */
    public void grantDepartmentAuthentication(HttpSession session, Department department) {
        session.setAttribute(SESSION_AUTHENTICATED_DEPT_ID, department.getId());
        session.setAttribute(SESSION_AUTHENTICATED_DEPT_NAME, department.getName());

        // Set Spring Security Context and persist it in the HTTP session
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                department.getName(),
                null,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_DEPARTMENT"))
        );
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
    }
}

