package ke.knest.erp.service;

import jakarta.servlet.http.HttpServletRequest;
import ke.knest.erp.entity.AuthAuditLog;
import ke.knest.erp.repository.AuthAuditLogRepository;
import ke.knest.erp.util.ClientIpResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuthAuditLogRepository auditLogRepository;

    public AuditLogService(AuthAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void recordEvent(String departmentName, String actorUsername, String eventType,
                            String status, HttpServletRequest request, String details) {
        String ip = ClientIpResolver.getClientIp(request);
        String userAgent = request != null ? request.getHeader("User-Agent") : "Internal System";

        AuthAuditLog entry = new AuthAuditLog(
                departmentName,
                actorUsername != null ? actorUsername : "ANONYMOUS",
                eventType,
                status,
                ip,
                userAgent,
                details
        );

        auditLogRepository.save(entry);
        log.info("[AUDIT] event='{}' dept='{}' actor='{}' status='{}' ip='{}' details='{}'",
                eventType, departmentName, actorUsername, status, ip, details);
    }
}

