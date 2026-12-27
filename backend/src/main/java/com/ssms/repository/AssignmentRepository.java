package com.ssms.repository;

import com.ssms.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByInstitutionIdOrderByDueDateDesc(Long institutionId);
    List<Assignment> findByFacultyIdOrderByDueDateDesc(Long facultyId);
    List<Assignment> findBySubjectIdOrderByDueDateDesc(Long subjectId);
    long countByInstitutionIdAndStatus(Long institutionId, String status);
    long countByFacultyIdAndStatus(Long facultyId, String status);
}
