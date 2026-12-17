package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.PortalContent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PortalContentRepository extends JpaRepository<PortalContent, Long> {
    List<PortalContent> findByContentKindAndActiveTrueOrderById(String contentKind);
    Optional<PortalContent> findByContentKindAndContentKey(String contentKind, String contentKey);
}
