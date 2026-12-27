package com.ssms.repository;

import com.ssms.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByStudentIdAndSubjectIdAndAttendanceDateAndSessionSlot(
            Long studentId, Long subjectId, LocalDate attendanceDate, String sessionSlot);

    List<Attendance> findByStudentIdOrderByAttendanceDateDesc(Long studentId);
    List<Attendance> findByStudentIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(Long studentId, LocalDate from, LocalDate to);
    List<Attendance> findBySubjectIdAndAttendanceDateOrderByStudentIdAsc(Long subjectId, LocalDate date);
    List<Attendance> findByInstitutionIdAndAttendanceDateBetween(Long instId, LocalDate from, LocalDate to);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.id = :studentId")
    long countTotalByStudent(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.id = :studentId AND a.status IN ('PRESENT','LATE')")
    long countPresentByStudent(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.institution.id = :instId")
    long countTotalByInstitution(@Param("instId") Long instId);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.institution.id = :instId AND a.status IN ('PRESENT','LATE')")
    long countPresentByInstitution(@Param("instId") Long instId);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.department.id = :deptId")
    long countTotalByDepartment(@Param("deptId") Long deptId);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.department.id = :deptId AND a.status IN ('PRESENT','LATE')")
    long countPresentByDepartment(@Param("deptId") Long deptId);

    @Query("SELECT a.subject.id, a.subject.code, a.subject.name, COUNT(a), " +
           "SUM(CASE WHEN a.status IN ('PRESENT','LATE') THEN 1 ELSE 0 END) " +
           "FROM Attendance a WHERE a.student.id = :studentId " +
           "GROUP BY a.subject.id, a.subject.code, a.subject.name")
    List<Object[]> subjectSummaryForStudent(@Param("studentId") Long studentId);

    @Query("SELECT a.student.id, a.student.studentCode, CONCAT(a.student.user.firstName,' ',a.student.user.lastName), " +
           "a.student.department.name, COUNT(a), SUM(CASE WHEN a.status IN ('PRESENT','LATE') THEN 1 ELSE 0 END) " +
           "FROM Attendance a WHERE a.institution.id = :instId " +
           "GROUP BY a.student.id, a.student.studentCode, a.student.user.firstName, a.student.user.lastName, a.student.department.name")
    List<Object[]> studentSummaryForInstitution(@Param("instId") Long instId);
}
