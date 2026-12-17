package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.PortalOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PortalOrderRepository extends JpaRepository<PortalOrder, Long> {
    List<PortalOrder> findAllByOrderByCreatedAtDesc();
}
