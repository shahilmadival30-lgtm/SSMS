package com.ssms.repository;

import com.ssms.entity.Faculty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    Optional<Faculty> findByUserIdAndDeletedFalse(Long userId);
    long countByInstitutionIdAndDeletedFalse(Long institutionId);
    long countByDepartmentIdAndDeletedFalse(Long departmentId);
    List<Faculty> findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(Long institutionId);
    List<Faculty> findByDepartmentIdAndDeletedFalse(Long departmentId);

    @Query("SELECT f FROM Faculty f JOIN f.user u WHERE f.deleted = false " +
           "AND (:instId IS NULL OR f.institution.id = :instId) " +
           "AND (:deptId IS NULL OR f.department.id = :deptId) " +
           "AND (:q = '' OR LOWER(CONCAT(u.firstName,' ',u.lastName,' ',f.facultyCode,' ',u.email,' ',f.designation)) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Faculty> search(@Param("instId") Long instId, @Param("deptId") Long deptId, @Param("q") String q, Pageable pageable);
}
