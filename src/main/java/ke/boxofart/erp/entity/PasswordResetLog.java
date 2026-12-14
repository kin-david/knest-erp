package ke.boxofart.erp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "password_reset_logs")
public class PasswordResetLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "developer_username", nullable = false, length = 100)
    private String developerUsername;

    @Column(name = "reset_at", nullable = false)
    private LocalDateTime resetAt = LocalDateTime.now();

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "hod_notified_email", nullable = false, length = 180)
    private String hodNotifiedEmail;

    @Column(name = "email_notification_sent", nullable = false)
    private boolean emailNotificationSent = false;

    @Column(length = 500)
    private String notes;

    public PasswordResetLog() {
    }

    public PasswordResetLog(Department department, String developerUsername, String ipAddress,
                            String hodNotifiedEmail, boolean emailNotificationSent, String notes) {
        this.department = department;
        this.developerUsername = developerUsername;
        this.resetAt = LocalDateTime.now();
        this.ipAddress = ipAddress;
        this.hodNotifiedEmail = hodNotifiedEmail;
        this.emailNotificationSent = emailNotificationSent;
        this.notes = notes;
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

    public String getDeveloperUsername() {
        return developerUsername;
    }

    public void setDeveloperUsername(String developerUsername) {
        this.developerUsername = developerUsername;
    }

    public LocalDateTime getResetAt() {
        return resetAt;
    }

    public void setResetAt(LocalDateTime resetAt) {
        this.resetAt = resetAt;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getHodNotifiedEmail() {
        return hodNotifiedEmail;
    }

    public void setHodNotifiedEmail(String hodNotifiedEmail) {
        this.hodNotifiedEmail = hodNotifiedEmail;
    }

    public boolean isEmailNotificationSent() {
        return emailNotificationSent;
    }

    public void setEmailNotificationSent(boolean emailNotificationSent) {
        this.emailNotificationSent = emailNotificationSent;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}

