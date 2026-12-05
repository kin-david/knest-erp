package ke.knest.erp.dto;

import java.time.LocalDateTime;

public class DepartmentSummaryDto {

    private Long id;
    private String name;
    private String code;
    private String hodName;
    private String hodEmail;
    private String maskedEmail;
    private LocalDateTime lastOtpVerifiedAt;
    private long daysRemaining;
    private boolean otpRequired;
    private boolean locked;
    private boolean active;

    public DepartmentSummaryDto() {
    }

    public DepartmentSummaryDto(Long id, String name, String code, String hodName, String hodEmail,
                                String maskedEmail, LocalDateTime lastOtpVerifiedAt,
                                long daysRemaining, boolean otpRequired, boolean locked, boolean active) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.hodName = hodName;
        this.hodEmail = hodEmail;
        this.maskedEmail = maskedEmail;
        this.lastOtpVerifiedAt = lastOtpVerifiedAt;
        this.daysRemaining = daysRemaining;
        this.otpRequired = otpRequired;
        this.locked = locked;
        this.active = active;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getHodName() {
        return hodName;
    }

    public void setHodName(String hodName) {
        this.hodName = hodName;
    }

    public String getHodEmail() {
        return hodEmail;
    }

    public void setHodEmail(String hodEmail) {
        this.hodEmail = hodEmail;
    }

    public String getMaskedEmail() {
        return maskedEmail;
    }

    public void setMaskedEmail(String maskedEmail) {
        this.maskedEmail = maskedEmail;
    }

    public LocalDateTime getLastOtpVerifiedAt() {
        return lastOtpVerifiedAt;
    }

    public void setLastOtpVerifiedAt(LocalDateTime lastOtpVerifiedAt) {
        this.lastOtpVerifiedAt = lastOtpVerifiedAt;
    }

    public long getDaysRemaining() {
        return daysRemaining;
    }

    public void setDaysRemaining(long daysRemaining) {
        this.daysRemaining = daysRemaining;
    }

    public boolean isOtpRequired() {
        return otpRequired;
    }

    public void setOtpRequired(boolean otpRequired) {
        this.otpRequired = otpRequired;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

