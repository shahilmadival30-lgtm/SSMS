package com.ssms.repository;

import com.ssms.entity.GradingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradingRuleRepository extends JpaRepository<GradingRule, Long> {
    List<GradingRule> findByInstitutionIdOrderByMinPercentageDesc(Long institutionId);
}
