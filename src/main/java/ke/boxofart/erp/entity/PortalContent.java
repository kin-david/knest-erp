package ke.boxofart.erp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_content")
public class PortalContent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_kind", nullable = false, length = 40)
    private String contentKind;

    @Column(name = "content_key", nullable = false, length = 120)
    private String contentKey;

    @Lob
    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public PortalContent() {}

    public PortalContent(String contentKind, String contentKey, String payloadJson) {
        this.contentKind = contentKind;
        this.contentKey = contentKey;
        this.payloadJson = payloadJson;
    }

    public Long getId() { return id; }
    public String getContentKind() { return contentKind; }
    public String getContentKey() { return contentKey; }
    public String getPayloadJson() { return payloadJson; }
    public boolean isActive() { return active; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setContentKind(String contentKind) { this.contentKind = contentKind; }
    public void setContentKey(String contentKey) { this.contentKey = contentKey; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }
    public void setActive(boolean active) { this.active = active; }
}
