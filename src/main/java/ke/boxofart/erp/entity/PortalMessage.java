package ke.boxofart.erp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_messages")
public class PortalMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "thread_key", nullable = false, length = 100)
    private String threadKey;

    @Column(name = "user_name", nullable = false, length = 150)
    private String userName;

    @Column(name = "user_email", length = 180)
    private String userEmail;

    @Column(name = "user_phone", length = 60)
    private String userPhone;

    @Column(nullable = false, length = 200)
    private String subject;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "sender_type", nullable = false, length = 20)
    private String senderType = "USER";

    @Column(name = "sender_name", length = 150)
    private String senderName;

    @Column(name = "is_read")
    private boolean read = false;

    @Column(name = "assigned_to", length = 120)
    private String assignedTo;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void touch() { this.createdAt = LocalDateTime.now(); }

    public PortalMessage() {}

    public Long getId() { return id; }
    public String getThreadKey() { return threadKey; }
    public String getUserName() { return userName; }
    public String getUserEmail() { return userEmail; }
    public String getUserPhone() { return userPhone; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public String getSenderType() { return senderType; }
    public String getSenderName() { return senderName; }
    public boolean isRead() { return read; }
    public String getAssignedTo() { return assignedTo; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setThreadKey(String threadKey) { this.threadKey = threadKey; }
    public void setUserName(String userName) { this.userName = userName; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public void setSubject(String subject) { this.subject = subject; }
    public void setBody(String body) { this.body = body; }
    public void setSenderType(String senderType) { this.senderType = senderType; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public void setRead(boolean read) { this.read = read; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
}
