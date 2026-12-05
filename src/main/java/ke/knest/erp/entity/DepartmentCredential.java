package ke.knest.erp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "department_credentials")
public class DepartmentCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", nullable = false, unique = true)
    private Department department;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "last_otp_verified_at")
    private LocalDateTime lastOtpVerifiedAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "is_locked", nullable = false)
    private boolean locked = false;

    @Column(name = "locked_at")
    private LocalDateTime lockedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public DepartmentCredential() {
    }

    public DepartmentCredential(Department department, String passwordHash) {
        this.department = department;
        this.passwordHash = passwordHash;
        this.lastOtpVerifiedAt = null;
        this.failedLoginAttempts = 0;
        this.locked = false;
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Determines whether weekly OTP verification is required.
     * Required if never verified before, or if >= validityDays (default 7 days) have elapsed.
     */
    public boolean isOtpRequired(int validityDays) {
        if (lastOtpVerifiedAt == null) {
            return true;
        }
        long days = ChronoUnit.DAYS.between(lastOtpVerifiedAt, LocalDateTime.now());
        return days >= validityDays;
    }

    /**
     * Calculates the number of full days remaining before the next weekly OTP is due.
     * Returns 0 if OTP is due or overdue.
     */
    public long getDaysUntilNextOtp(int validityDays) {
        if (lastOtpVerifiedAt == null) {
            return 0;
        }
        long daysElapsed = ChronoUnit.DAYS.between(lastOtpVerifiedAt, LocalDateTime.now());
        long remaining = validityDays - daysElapsed;
        return Math.max(0, remaining);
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

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getLastOtpVerifiedAt() {
        return lastOtpVerifiedAt;
    }

    public void setLastOtpVerifiedAt(LocalDateTime lastOtpVerifiedAt) {
        this.lastOtpVerifiedAt = lastOtpVerifiedAt;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = failedLoginAttempts;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public LocalDateTime getLockedAt() {
        return lockedAt;
    }

    public void setLockedAt(LocalDateTime lockedAt) {
        this.lockedAt = lockedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

