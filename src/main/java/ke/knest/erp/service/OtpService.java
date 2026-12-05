package ke.knest.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import ke.knest.erp.entity.OtpVerification;
import ke.knest.erp.repository.DepartmentCredentialRepository;
import ke.knest.erp.repository.OtpVerificationRepository;
import ke.knest.erp.util.OtpGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    private final OtpVerificationRepository otpRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailService;
    private final AuditLogService auditLogService;

    @Value("${knest.security.otp.expiration-minutes:5}")
    private int expirationMinutes;

    @Value("${knest.security.otp.resend-cooldown-seconds:60}")
    private int resendCooldownSeconds;

    @Value("${knest.security.otp.max-resend-attempts:3}")
    private int maxResends;

    @Value("${knest.security.otp.max-failed-attempts:5}")
    private int maxFailedAttempts;

    public OtpService(OtpVerificationRepository otpRepository,
                      DepartmentCredentialRepository credentialRepository,
                      PasswordEncoder passwordEncoder,
                      EmailNotificationService emailService,
                      AuditLogService auditLogService) {
        this.otpRepository = otpRepository;
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
    }

    /**
     * Generates a new 6-digit OTP, invalidates previous ones, hashes and persists it,
     * then dispatches it exclusively to the registered Head of Department email.
     */
    @Transactional
    public void generateAndSendOtp(Department department, HttpServletRequest request) {
        // 1. Invalidate any previous pending OTPs
        otpRepository.invalidatePreviousOtps(department);

        // 2. Generate secure 6-digit code
        String rawOtp = OtpGenerator.generate6DigitOtp();
        String hashedOtp = passwordEncoder.encode(rawOtp);

        // 3. Persist new record
        OtpVerification otp = new OtpVerification(department, hashedOtp, expirationMinutes);
        otpRepository.save(otp);

        // 4. Send via email to HOD
        emailService.sendOtpEmail(department.getHodEmail(), department.getHodName(), department.getName(), rawOtp, expirationMinutes);

        // 5. Audit log
        auditLogService.recordEvent(
                department.getName(),
                department.getName(),
                "OTP_GENERATED",
                "SUCCESS",
                request,
                "New 6-digit OTP generated with " + expirationMinutes + "-minute expiry; dispatched to HOD."
        );
    }

    public enum OtpVerificationResult {
        SUCCESS,
        INVALID_CODE,
        EXPIRED,
        MAX_ATTEMPTS_EXCEEDED,
        NO_ACTIVE_OTP
    }

    public static class VerificationStatus {
        private final OtpVerificationResult result;
        private final String message;
        private final int remainingAttempts;

        public VerificationStatus(OtpVerificationResult result, String message, int remainingAttempts) {
            this.result = result;
            this.message = message;
            this.remainingAttempts = remainingAttempts;
        }

        public OtpVerificationResult getResult() {
            return result;
        }

        public String getMessage() {
            return message;
        }

        public int getRemainingAttempts() {
            return remainingAttempts;
        }

        public boolean isSuccess() {
            return result == OtpVerificationResult.SUCCESS;
        }
    }

    /**
     * Validates the submitted OTP against the department's latest active record.
     */
    @Transactional
    public VerificationStatus verifyOtp(Department department, String rawOtp, HttpServletRequest request) {
        Optional<OtpVerification> opt = otpRepository.findTopByDepartmentAndUsedFalseOrderByCreatedAtDesc(department);
        if (opt.isEmpty()) {
            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_VERIFY", "FAIL", request, "No active OTP found");
            return new VerificationStatus(OtpVerificationResult.NO_ACTIVE_OTP, "No active OTP session found. Please request a new code.", 0);
        }

        OtpVerification otp = opt.get();

        // Check if expired
        if (otp.isExpired()) {
            otp.setUsed(true);
            otpRepository.save(otp);
            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_EXPIRED", "FAIL", request, "Submitted OTP has expired");
            return new VerificationStatus(OtpVerificationResult.EXPIRED, "The OTP has expired. Please request a new code.", 0);
        }

        // Check if locked due to too many failed attempts
        if (otp.isLocked(maxFailedAttempts)) {
            otp.setUsed(true);
            otpRepository.save(otp);
            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_LOCKED", "BLOCKED", request, "Maximum OTP entry attempts exceeded");
            return new VerificationStatus(OtpVerificationResult.MAX_ATTEMPTS_EXCEEDED, "Maximum verification attempts exceeded. Please request a new OTP.", 0);
        }

        // Verify match
        boolean matches = passwordEncoder.matches(rawOtp, otp.getOtpHash());
        if (matches) {
            // Mark single-use OTP as used
            otp.setUsed(true);
            otpRepository.save(otp);

            // Update department credential last OTP verification date to now!
            Optional<DepartmentCredential> credOpt = credentialRepository.findByDepartment(department);
            if (credOpt.isEmpty()) {
                auditLogService.recordEvent(department.getName(), department.getName(), "OTP_VERIFY_FAIL", "FAIL", request,
                        "Department credentials missing during OTP verification");
                return new VerificationStatus(OtpVerificationResult.NO_ACTIVE_OTP,
                        "Department credentials are not provisioned. Contact an authorized developer.", 0);
            }

            DepartmentCredential cred = credOpt.get();
            cred.setLastOtpVerifiedAt(LocalDateTime.now());
            cred.setFailedLoginAttempts(0);
            credentialRepository.save(cred);

            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_VERIFY_SUCCESS", "SUCCESS", request, "Weekly OTP successfully verified");
            return new VerificationStatus(OtpVerificationResult.SUCCESS, "Verification successful.", maxFailedAttempts);
        } else {
            // Increment failed attempt
            otp.setAttemptsCount(otp.getAttemptsCount() + 1);
            int remaining = Math.max(0, maxFailedAttempts - otp.getAttemptsCount());

            if (remaining == 0) {
                otp.setUsed(true);
            }
            otpRepository.save(otp);

            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_VERIFY_FAIL", "FAIL", request,
                    "Invalid OTP entered. Attempt " + otp.getAttemptsCount() + " of " + maxFailedAttempts);

            String msg = remaining > 0
                    ? "Invalid verification code. You have " + remaining + " attempt(s) remaining."
                    : "Invalid code. Maximum attempts exceeded. Please request a new OTP.";

            return new VerificationStatus(
                    remaining > 0 ? OtpVerificationResult.INVALID_CODE : OtpVerificationResult.MAX_ATTEMPTS_EXCEEDED,
                    msg,
                    remaining
            );
        }
    }

    public static class ResendStatus {
        private final boolean success;
        private final String message;
        private final long cooldownSecondsRemaining;

        public ResendStatus(boolean success, String message, long cooldownSecondsRemaining) {
            this.success = success;
            this.message = message;
            this.cooldownSecondsRemaining = cooldownSecondsRemaining;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public long getCooldownSecondsRemaining() {
            return cooldownSecondsRemaining;
        }
    }

    /**
     * Resends a new OTP subject to rate limiting and cooldown constraints.
     */
    @Transactional
    public ResendStatus resendOtp(Department department, HttpServletRequest request) {
        Optional<OtpVerification> opt = otpRepository.findTopByDepartmentAndUsedFalseOrderByCreatedAtDesc(department);

        if (opt.isPresent()) {
            OtpVerification current = opt.get();

            // Check rate limit: cooldown
            if (!current.canResend(resendCooldownSeconds, maxResends)) {
                if (current.getResendCount() >= maxResends) {
                    auditLogService.recordEvent(department.getName(), department.getName(), "OTP_RESEND_BLOCKED", "BLOCKED", request, "Maximum resend limit reached");
                    return new ResendStatus(false, "Maximum OTP resend limit reached for this session. Please try logging in again later.", 0);
                }
                long wait = current.getSecondsUntilResendAllowed(resendCooldownSeconds);
                auditLogService.recordEvent(department.getName(), department.getName(), "OTP_RESEND_RATE_LIMITED", "RATE_LIMITED", request, "Resend cooldown active. " + wait + "s remaining");
                return new ResendStatus(false, "Please wait " + wait + " seconds before requesting another code.", wait);
            }

            int nextResendCount = current.getResendCount() + 1;
            current.setUsed(true);
            otpRepository.save(current);

            // Generate fresh code
            String rawOtp = OtpGenerator.generate6DigitOtp();
            String hashedOtp = passwordEncoder.encode(rawOtp);

            OtpVerification nextOtp = new OtpVerification(department, hashedOtp, expirationMinutes);
            nextOtp.setResendCount(nextResendCount);
            nextOtp.setLastResendAt(LocalDateTime.now());
            otpRepository.save(nextOtp);

            emailService.sendOtpEmail(department.getHodEmail(), department.getHodName(), department.getName(), rawOtp, expirationMinutes);

            auditLogService.recordEvent(department.getName(), department.getName(), "OTP_RESENT", "SUCCESS", request,
                    "Resent new OTP (attempt " + nextResendCount + " of " + maxResends + ") to HOD");

            return new ResendStatus(true, "A new 6-digit verification code has been dispatched to the Head of Department.", resendCooldownSeconds);
        } else {
            // If no active record, generate fresh one
            generateAndSendOtp(department, request);
            return new ResendStatus(true, "A verification code has been dispatched to the Head of Department.", resendCooldownSeconds);
        }
    }
}

