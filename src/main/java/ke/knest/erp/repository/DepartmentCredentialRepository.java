package ke.knest.erp.repository;

import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DepartmentCredentialRepository extends JpaRepository<DepartmentCredential, Long> {

    Optional<DepartmentCredential> findByDepartment(Department department);

    Optional<DepartmentCredential> findByDepartment_NameIgnoreCase(String departmentName);

    Optional<DepartmentCredential> findByDepartment_Id(Long departmentId);
}

