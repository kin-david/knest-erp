package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.PortalAdminUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PortalAdminUserRepository extends JpaRepository<PortalAdminUser, Long> {
    Optional<PortalAdminUser> findByUsernameIgnoreCase(String username);
}
