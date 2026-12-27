package com.ssms.repository;

import com.ssms.entity.FacultyAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FacultyAttendanceRepository extends JpaRepository<FacultyAttendance, Long> {
    Optional<FacultyAttendance> findByFacultyIdAndAttendanceDate(Long facultyId, LocalDate date);
    List<FacultyAttendance> findByInstitutionIdAndAttendanceDateOrderByFacultyIdAsc(Long instId, LocalDate date);
    List<FacultyAttendance> findByFacultyIdOrderByAttendanceDateDesc(Long facultyId);
}
