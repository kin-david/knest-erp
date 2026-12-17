package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.PortalActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PortalActivityLogRepository extends JpaRepository<PortalActivityLog, Long> {
    List<PortalActivityLog> findTop50ByOrderByIdDesc();
}
