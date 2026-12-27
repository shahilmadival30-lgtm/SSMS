package com.ssms.repository;

import com.ssms.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    List<AcademicYear> findByInstitutionIdOrderByStartDateDesc(Long institutionId);
    Optional<AcademicYear> findFirstByInstitutionIdAndCurrentTrue(Long institutionId);
}
