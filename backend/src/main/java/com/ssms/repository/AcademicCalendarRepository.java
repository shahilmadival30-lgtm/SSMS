package com.ssms.repository;

import com.ssms.entity.AcademicCalendar;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AcademicCalendarRepository extends JpaRepository<AcademicCalendar, Long> {
    List<AcademicCalendar> findByInstitutionIdOrderByStartDateAsc(Long institutionId);
}
