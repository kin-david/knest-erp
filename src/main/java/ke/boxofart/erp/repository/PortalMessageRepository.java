package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.PortalMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PortalMessageRepository extends JpaRepository<PortalMessage, Long> {
    List<PortalMessage> findByThreadKeyOrderByIdAsc(String threadKey);
    List<PortalMessage> findAllByOrderByIdDesc();
    long countBySenderTypeAndReadFalse(String senderType);
}
