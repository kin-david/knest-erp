package ke.knest.erp.repository;

import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    /**
     * Finds the latest active (unused) OTP for a department.
     */
    Optional<OtpVerification> findTopByDepartmentAndUsedFalseOrderByCreatedAtDesc(Department department);

    /**
     * Invalidates (marks used) all previous pending OTPs for this department.
     */
    @Modifying
    @Query("UPDATE OtpVerification o SET o.used = true WHERE o.department = :department AND o.used = false")
    void invalidatePreviousOtps(@Param("department") Department department);
}

