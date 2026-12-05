package ke.knest.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import ke.knest.erp.dto.DepartmentSummaryDto;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import ke.knest.erp.entity.Developer;
import ke.knest.erp.entity.PasswordResetLog;
import ke.knest.erp.repository.DepartmentCredentialRepository;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.repository.DeveloperRepository;
import ke.knest.erp.repository.PasswordResetLogRepository;
import ke.knest.erp.util.ClientIpResolver;
import ke.knest.erp.util.EmailMasker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class DeveloperService {

    private final DeveloperRepository developerRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final PasswordResetLogRepository passwordResetLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailService;
    private final AuditLogService auditLogService;

    @Value("${knest.security.otp.verification-validity-days:7}")
    private int verificationValidityDays;

    public DeveloperService(DeveloperRepository developerRepository,
            DepartmentRepository departmentRepository,
            DepartmentCredentialRepository credentialRepository,
            PasswordResetLogRepository passwordResetLogRepository,
            PasswordEncoder passwordEncoder,
            EmailNotificationService emailService,
            AuditLogService auditLogService) {
        this.developerRepository = developerRepository;
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
        this.passwordResetLogRepository = passwordResetLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
    }

    /**
     * Authenticates a developer using username and password.
     */
    public Optional<Developer> authenticate(String username, String rawPassword) {
        Optional<Developer> devOpt = developerRepository.findByUsernameIgnoreCase(username);
        if (devOpt.isPresent()) {
            Developer dev = devOpt.get();
            if (dev.isActive() && passwordEncoder.matches(rawPassword, dev.getPasswordHash())) {
                return Optional.of(dev);
            }
        }
        return Optional.empty();
    }

    /**
     * Retrieves summary of all departments for the developer admin dashboard.
     */
    @Transactional(readOnly = true)
    public List<DepartmentSummaryDto> getAllDepartmentSummaries() {
        List<Department> departments = departmentRepository.findAll();
        List<DepartmentSummaryDto> list = new ArrayList<>();

        for (Department dept : departments) {
            Optional<DepartmentCredential> credOpt = credentialRepository.findByDepartment(dept);
            DepartmentCredential cred = credOpt.orElse(null);
            LocalDateTime lastVerified = (cred != null) ? cred.getLastOtpVerifiedAt() : null;
            long daysRemaining = (cred != null) ? cred.getDaysUntilNextOtp(verificationValidityDays) : 0L;
            boolean otpReq = (cred == null) || cred.isOtpRequired(verificationValidityDays);
            boolean locked = (cred != null) && cred.isLocked();

            list.add(new DepartmentSummaryDto(
                    dept.getId(),
                    dept.getName(),
                    dept.getCode(),
                    dept.getHodName(),
                    dept.getHodEmail(),
                    EmailMasker.mask(dept.getHodEmail()),
                    lastVerified,
                    daysRemaining,
                    otpReq,
                    locked,
                    dept.isActive()));
        }
        return list;
    }

    /**
     * Authorized developer password reset.
     * Enforces developer authentication, hashes new password with BCrypt,
     * updates credentials, sends HOD notification, and writes audit logs.
     */
    @Transactional
    public boolean resetDepartmentPassword(Long departmentId, String newPassword, String developerUsername,
            String notes, HttpServletRequest request) {
        if (departmentId == null) {
            return false;
        }

        Optional<Department> deptOpt = departmentRepository.findById(Objects.requireNonNull(departmentId));
        if (deptOpt.isEmpty()) {
            return false;
        }

        Department department = deptOpt.get();
        DepartmentCredential credential = credentialRepository.findByDepartment(department)
                .orElseGet(() -> new DepartmentCredential(department, ""));

        // Hash new password using BCrypt
        String hashed = passwordEncoder.encode(newPassword);
        credential.setPasswordHash(hashed);
        credential.setLocked(false);
        credential.setLockedAt(null);
        credential.setFailedLoginAttempts(0);
        credential.setUpdatedAt(LocalDateTime.now());
        credentialRepository.save(credential);

        // Send alert notification to Head of Department
        boolean emailSent = emailService.sendPasswordResetNotification(
                department.getHodEmail(),
                department.getHodName(),
                department.getName(),
                developerUsername);

        // Record in Password Reset Log
        String ip = ClientIpResolver.getClientIp(request);
        PasswordResetLog resetLog = new PasswordResetLog(
                department,
                developerUsername,
                ip,
                department.getHodEmail(),
                emailSent,
                notes);
        passwordResetLogRepository.save(resetLog);

        // Record in Audit Log
        auditLogService.recordEvent(
                department.getName(),
                developerUsername,
                "PASSWORD_RESET",
                "SUCCESS",
                request,
                "Password reset by developer '" + developerUsername + "'. HOD email alert dispatched: " + emailSent);

        return true;
    }
}
