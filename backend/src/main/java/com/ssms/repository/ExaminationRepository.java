package com.ssms.repository;

import com.ssms.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {
    List<Examination> findByInstitutionIdOrderByStartDateDesc(Long institutionId);
    List<Examination> findByInstitutionIdAndStatusOrderByStartDateDesc(Long institutionId, String status);
    long countByInstitutionId(Long institutionId);
}
