package com.ssms.repository;

import com.ssms.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    List<Semester> findByCourseIdOrderBySemesterNumberAsc(Long courseId);
}
