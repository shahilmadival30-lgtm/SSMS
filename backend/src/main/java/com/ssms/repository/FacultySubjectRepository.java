package com.ssms.repository;

import com.ssms.entity.FacultySubject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FacultySubjectRepository extends JpaRepository<FacultySubject, Long> {
    List<FacultySubject> findByFacultyId(Long facultyId);
    List<FacultySubject> findBySubjectId(Long subjectId);
    boolean existsByFacultyIdAndSubjectIdAndSectionId(Long facultyId, Long subjectId, Long sectionId);
}
