package com.ssms.repository;

import com.ssms.entity.StudentFee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface StudentFeeRepository extends JpaRepository<StudentFee, Long> {
    List<StudentFee> findByInstitutionIdOrderByCreatedAtDesc(Long institutionId);
    List<StudentFee> findByStudentIdOrderByDueDateAsc(Long studentId);
    Optional<StudentFee> findByStudentIdAndFeeStructureId(Long studentId, Long feeStructureId);

    @Query("SELECT COALESCE(SUM(f.paidAmount), 0) FROM StudentFee f WHERE f.institution.id = :instId")
    BigDecimal sumPaidByInstitution(@Param("instId") Long instId);

    @Query("SELECT COALESCE(SUM(f.netAmount - f.paidAmount), 0) FROM StudentFee f WHERE f.institution.id = :instId AND f.status IN ('PENDING','PARTIAL','OVERDUE')")
    BigDecimal sumPendingByInstitution(@Param("instId") Long instId);

    @Query("SELECT COALESCE(SUM(f.paidAmount), 0) FROM StudentFee f")
    BigDecimal sumAllPaid();

    @Query("SELECT COALESCE(SUM(f.netAmount - f.paidAmount), 0) FROM StudentFee f WHERE f.status IN ('PENDING','PARTIAL','OVERDUE')")
    BigDecimal sumAllPending();
}
