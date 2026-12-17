package ke.boxofart.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import ke.boxofart.erp.repository.DepartmentCredentialRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.util.DepartmentSlugResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;

@Service
public class DepartmentAuthService {

    public static final String SESSION_AUTHENTICATED_DEPT_ID = "AUTHENTICATED_DEPT_ID";
    public static final String SESSION_AUTHENTICATED_DEPT_NAME = "AUTHENTICATED_DEPT_NAME";

    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final EmailNotificationService emailNotificationService;

    @Value("${boxofart.security.max-failed-attempts:5}")
    private int maxFailedLoginAttempts = 5;

    public DepartmentAuthService(DepartmentRepository departmentRepository,
                                 DepartmentCredentialRepository credentialRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuditLogService auditLogService,
                                 EmailNotificationService emailNotificationService) {
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
        this.emailNotificationService = emailNotificationService;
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

    public enum PasswordChangeResult {
        SUCCESS,
        DEPARTMENT_NOT_FOUND,
        CREDENTIALS_NOT_PROVISIONED,
        INVALID_CURRENT_PASSWORD,
        ACCOUNT_LOCKED
    }

    /**
     * Authenticates a department using its name and password.
     */
    @Transactional
    public LoginResult login(String departmentName, String rawPassword, HttpServletRequest request) {
        Optional<Department> deptOpt = DepartmentSlugResolver
                .resolveDepartmentName(departmentName, departmentRepository)
                .flatMap(departmentRepository::findByNameIgnoreCase);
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

    @Transactional
    public PasswordChangeResult changeDepartmentPassword(Long departmentId,
                                                         String currentPassword,
                                                         String newPassword,
                                                         HttpServletRequest request) {
        if (departmentId == null) {
            return PasswordChangeResult.DEPARTMENT_NOT_FOUND;
        }

        Optional<Department> departmentOpt = departmentRepository.findById(Objects.requireNonNull(departmentId));
        if (departmentOpt.isEmpty()) {
            return PasswordChangeResult.DEPARTMENT_NOT_FOUND;
        }

        Department department = departmentOpt.get();
        Optional<DepartmentCredential> credentialOpt = credentialRepository.findByDepartment(department);
        if (credentialOpt.isEmpty()) {
            auditLogService.recordEvent(
                    department.getName(),
                    department.getName(),
                    "DEPT_PASSWORD_CHANGE_FAIL",
                    "FAIL",
                    request,
                    "No credentials provisioned for self-service password change.");
            return PasswordChangeResult.CREDENTIALS_NOT_PROVISIONED;
        }

        DepartmentCredential credential = credentialOpt.get();
        if (credential.isLocked()) {
            auditLogService.recordEvent(
                    department.getName(),
                    department.getName(),
                    "DEPT_PASSWORD_CHANGE_BLOCKED",
                    "LOCKED",
                    request,
                    "Password change blocked because the department account is locked.");
            return PasswordChangeResult.ACCOUNT_LOCKED;
        }

        if (!passwordEncoder.matches(currentPassword, credential.getPasswordHash())) {
            int failedAttempts = credential.getFailedLoginAttempts() + 1;
            credential.setFailedLoginAttempts(failedAttempts);
            boolean accountLocked = failedAttempts >= maxFailedLoginAttempts;
            if (accountLocked) {
                credential.setLocked(true);
                credential.setLockedAt(LocalDateTime.now());
            }
            credentialRepository.save(credential);
            auditLogService.recordEvent(
                    department.getName(),
                    department.getName(),
                    accountLocked ? "DEPT_LOCKOUT" : "DEPT_PASSWORD_CHANGE_FAIL",
                    accountLocked ? "LOCKED" : "FAIL",
                    request,
                    accountLocked
                            ? "Account locked after " + maxFailedLoginAttempts + " failed password-change attempts."
                            : "Current password verification failed. Attempt " + failedAttempts + ".");
            return accountLocked ? PasswordChangeResult.ACCOUNT_LOCKED : PasswordChangeResult.INVALID_CURRENT_PASSWORD;
        }

        credential.setPasswordHash(passwordEncoder.encode(newPassword));
        credential.setFailedLoginAttempts(0);
        credential.setLocked(false);
        credential.setLockedAt(null);
        credentialRepository.save(credential);

        boolean notificationSent = emailNotificationService.sendDepartmentPasswordChangeNotification(
                department.getHodEmail(),
                department.getHodName(),
                department.getName());
        auditLogService.recordEvent(
                department.getName(),
                department.getName(),
                "DEPT_PASSWORD_CHANGE",
                "SUCCESS",
                request,
                "Department password changed through ICT dashboard self-service. HOD notification sent: "
                        + notificationSent);

        return PasswordChangeResult.SUCCESS;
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

    /**
     * Resolves an incoming department name, URL slug, or alias to the stored department name.
     */
    public Optional<String> resolveDepartmentName(String nameOrSlug) {
        return DepartmentSlugResolver.resolveDepartmentName(nameOrSlug, departmentRepository);
    }
}

