package ke.boxofart.erp.repository;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.DepartmentCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DepartmentCredentialRepository extends JpaRepository<DepartmentCredential, Long> {

    Optional<DepartmentCredential> findByDepartment(Department department);

    Optional<DepartmentCredential> findByDepartment_NameIgnoreCase(String departmentName);

    Optional<DepartmentCredential> findByDepartment_Id(Long departmentId);
}

