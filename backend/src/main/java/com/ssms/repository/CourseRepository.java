package com.ssms.repository;

import com.ssms.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByInstitutionIdAndDeletedFalseOrderByNameAsc(Long institutionId);
    List<Course> findByDepartmentIdAndDeletedFalseOrderByNameAsc(Long departmentId);
    long countByInstitutionIdAndDeletedFalse(Long institutionId);
}
