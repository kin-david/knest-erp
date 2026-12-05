package ke.knest.erp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "otp_verifications")
public class OtpVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "attempts_count", nullable = false)
    private int attemptsCount = 0;

    @Column(name = "is_used", nullable = false)
    private boolean used = false;

    @Column(name = "resend_count", nullable = false)
    private int resendCount = 0;

    @Column(name = "last_resend_at")
    private LocalDateTime lastResendAt;

    public OtpVerification() {
    }

    public OtpVerification(Department department, String otpHash, int expirationMinutes) {
        this.department = department;
        this.otpHash = otpHash;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = LocalDateTime.now().plusMinutes(expirationMinutes);
        this.attemptsCount = 0;
        this.used = false;
        this.resendCount = 0;
        this.lastResendAt = null;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(this.expiresAt);
    }

    public boolean isLocked(int maxAttempts) {
        return this.attemptsCount >= maxAttempts;
    }

    public boolean canResend(int cooldownSeconds, int maxResends) {
        if (this.resendCount >= maxResends) {
            return false;
        }
        if (this.lastResendAt == null) {
            return true;
        }
        long secondsSinceLast = ChronoUnit.SECONDS.between(this.lastResendAt, LocalDateTime.now());
        return secondsSinceLast >= cooldownSeconds;
    }

    public long getSecondsUntilResendAllowed(int cooldownSeconds) {
        if (this.lastResendAt == null) {
            return 0;
        }
        long secondsSinceLast = ChronoUnit.SECONDS.between(this.lastResendAt, LocalDateTime.now());
        long waitTime = cooldownSeconds - secondsSinceLast;
        return Math.max(0, waitTime);
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public void setOtpHash(String otpHash) {
        this.otpHash = otpHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public int getAttemptsCount() {
        return attemptsCount;
    }

    public void setAttemptsCount(int attemptsCount) {
        this.attemptsCount = attemptsCount;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public int getResendCount() {
        return resendCount;
    }

    public void setResendCount(int resendCount) {
        this.resendCount = resendCount;
    }

    public LocalDateTime getLastResendAt() {
        return lastResendAt;
    }

    public void setLastResendAt(LocalDateTime lastResendAt) {
        this.lastResendAt = lastResendAt;
    }
}

