package com.ssms.repository;

import com.ssms.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByInstitutionIdOrderByCreatedAtDesc(Long institutionId);
}
