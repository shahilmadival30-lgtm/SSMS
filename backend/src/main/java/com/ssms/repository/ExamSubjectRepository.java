package com.ssms.repository;

import com.ssms.entity.ExamSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExamSubjectRepository extends JpaRepository<ExamSubject, Long> {
    List<ExamSubject> findByExaminationIdOrderByExamDateAsc(Long examinationId);
    Optional<ExamSubject> findByExaminationIdAndSubjectId(Long examinationId, Long subjectId);
}
