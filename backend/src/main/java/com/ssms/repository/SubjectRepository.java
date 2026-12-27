package com.ssms.repository;

import com.ssms.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    List<Subject> findByInstitutionIdAndDeletedFalseOrderByCodeAsc(Long institutionId);
    List<Subject> findByCourseIdAndSemesterIdAndDeletedFalseOrderByCodeAsc(Long courseId, Long semesterId);
    List<Subject> findByDepartmentIdAndDeletedFalseOrderByCodeAsc(Long departmentId);
    long countByInstitutionIdAndDeletedFalse(Long institutionId);
}
