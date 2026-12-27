package com.ssms.repository;

import com.ssms.entity.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SectionRepository extends JpaRepository<Section, Long> {
    List<Section> findByInstitutionIdOrderByNameAsc(Long institutionId);
    List<Section> findByCourseIdAndSemesterIdOrderByNameAsc(Long courseId, Long semesterId);
}
