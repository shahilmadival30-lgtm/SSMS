package com.ssms.repository;

import com.ssms.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByInstitutionIdAndDeletedFalseOrderByNameAsc(Long institutionId);
    List<Department> findByDeletedFalseOrderByNameAsc();
    Optional<Department> findByInstitutionIdAndCode(Long institutionId, String code);
    List<Department> findByHodUserIdAndDeletedFalse(Long hodUserId);
    long countByInstitutionIdAndDeletedFalse(Long institutionId);
}
