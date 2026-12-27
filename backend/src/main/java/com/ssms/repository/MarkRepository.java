package com.ssms.repository;

import com.ssms.entity.Mark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MarkRepository extends JpaRepository<Mark, Long> {
    Optional<Mark> findByExaminationIdAndSubjectIdAndStudentId(Long examId, Long subjectId, Long studentId);
    List<Mark> findByExaminationIdAndStudentId(Long examId, Long studentId);
    List<Mark> findByExaminationIdAndSubjectId(Long examId, Long subjectId);
    List<Mark> findByExaminationId(Long examId);
    List<Mark> findByStudentId(Long studentId);
}
