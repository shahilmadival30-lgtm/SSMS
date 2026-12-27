package com.ssms.repository;

import com.ssms.entity.Institution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InstitutionRepository extends JpaRepository<Institution, Long> {
    Optional<Institution> findByCode(String code);
    boolean existsByCode(String code);
    List<Institution> findByDeletedFalseOrderByNameAsc();
    Page<Institution> findByDeletedFalse(Pageable pageable);
    long countByDeletedFalse();
    long countByDeletedFalseAndStatus(String status);
}
