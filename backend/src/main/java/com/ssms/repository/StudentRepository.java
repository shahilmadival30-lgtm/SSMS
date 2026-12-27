package com.ssms.repository;

import com.ssms.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserIdAndDeletedFalse(Long userId);
    Optional<Student> findByStudentCode(String studentCode);
    Optional<Student> findByAdmissionNumber(String admissionNumber);
    long countByInstitutionIdAndDeletedFalse(Long institutionId);
    long countByInstitutionIdAndDeletedFalseAndStatus(Long institutionId, String status);
    long countByDepartmentIdAndDeletedFalse(Long departmentId);
    long countByDeletedFalse();
    List<Student> findByInstitutionIdAndDeletedFalseOrderByStudentCodeAsc(Long institutionId);
    List<Student> findBySectionIdAndDeletedFalse(Long sectionId);
    List<Student> findByCourseIdAndSemesterIdAndDeletedFalse(Long courseId, Long semesterId);

    @Query("SELECT s FROM Student s JOIN s.user u WHERE s.deleted = false " +
           "AND (:instId IS NULL OR s.institution.id = :instId) " +
           "AND (:deptId IS NULL OR s.department.id = :deptId) " +
           "AND (:courseId IS NULL OR s.course.id = :courseId) " +
           "AND (:semesterId IS NULL OR s.semester.id = :semesterId) " +
           "AND (:status = '' OR s.status = :status) " +
           "AND (:q = '' OR LOWER(CONCAT(u.firstName,' ',u.lastName,' ',s.studentCode,' ',s.admissionNumber,' ',u.email)) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Student> search(@Param("instId") Long instId,
                         @Param("deptId") Long deptId,
                         @Param("courseId") Long courseId,
                         @Param("semesterId") Long semesterId,
                         @Param("status") String status,
                         @Param("q") String q,
                         Pageable pageable);
}
