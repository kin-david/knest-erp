package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);
}

