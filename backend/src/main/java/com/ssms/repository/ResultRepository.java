package com.ssms.repository;

import com.ssms.entity.Result;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ResultRepository extends JpaRepository<Result, Long> {
    Optional<Result> findByExaminationIdAndStudentId(Long examId, Long studentId);
    List<Result> findByExaminationIdOrderByPercentageDesc(Long examId);
    List<Result> findByStudentIdAndPublishedTrueOrderByPublishedAtDesc(Long studentId);
    List<Result> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Result> findByInstitutionIdAndPublishedTrue(Long institutionId);
    long countByInstitutionIdAndPublishedTrue(Long institutionId);
    long countByInstitutionIdAndPublishedTrueAndResultStatus(Long institutionId, String status);
}
