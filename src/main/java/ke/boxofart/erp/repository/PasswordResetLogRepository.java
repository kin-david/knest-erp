package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.PasswordResetLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PasswordResetLogRepository extends JpaRepository<PasswordResetLog, Long> {

    List<PasswordResetLog> findAllByOrderByResetAtDesc();

    List<PasswordResetLog> findTop20ByOrderByResetAtDesc();

    List<PasswordResetLog> findByDepartmentOrderByResetAtDesc(Department department);
}

