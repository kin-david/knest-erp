package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.AuthAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuthAuditLogRepository extends JpaRepository<AuthAuditLog, Long> {

    List<AuthAuditLog> findAllByOrderByTimestampDesc();

    List<AuthAuditLog> findTop50ByOrderByTimestampDesc();

    List<AuthAuditLog> findByDepartmentNameOrderByTimestampDesc(String departmentName);
}

