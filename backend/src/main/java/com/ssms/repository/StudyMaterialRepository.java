package com.ssms.repository;

import com.ssms.entity.StudyMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {
    List<StudyMaterial> findByInstitutionIdOrderByCreatedAtDesc(Long institutionId);
    List<StudyMaterial> findBySubjectIdOrderByCreatedAtDesc(Long subjectId);
}
