package com.ssms.service;

import com.ssms.entity.GradingRule;
import com.ssms.repository.GradingRuleRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class GradingService {
    private final GradingRuleRepository gradingRuleRepository;

    public GradingService(GradingRuleRepository gradingRuleRepository) {
        this.gradingRuleRepository = gradingRuleRepository;
    }

    public GradeOutcome resolveGrade(Long institutionId, BigDecimal percentage, boolean isAbsent) {
        if (isAbsent) {
            return new GradeOutcome("AB", BigDecimal.ZERO, false);
        }
        List<GradingRule> rules = gradingRuleRepository.findByInstitutionIdOrderByMinPercentageDesc(institutionId);
        if (!rules.isEmpty()) {
            for (GradingRule r : rules) {
                if (percentage.compareTo(r.getMinPercentage()) >= 0 && percentage.compareTo(r.getMaxPercentage()) <= 0) {
                    return new GradeOutcome(r.getGradeLetter(), r.getGradePoint(), r.isPassing());
                }
            }
            GradingRule lowest = rules.get(rules.size() - 1);
            return new GradeOutcome(lowest.getGradeLetter(), lowest.getGradePoint(), lowest.isPassing());
        }
        // Standard 10-point institutional fallback
        double p = percentage.doubleValue();
        if (p >= 90) return new GradeOutcome("O", bd("10.00"), true);
        if (p >= 80) return new GradeOutcome("A+", bd("9.00"), true);
        if (p >= 70) return new GradeOutcome("A", bd("8.00"), true);
        if (p >= 60) return new GradeOutcome("B+", bd("7.00"), true);
        if (p >= 50) return new GradeOutcome("B", bd("6.00"), true);
        if (p >= 45) return new GradeOutcome("C", bd("5.00"), true);
        if (p >= 40) return new GradeOutcome("P", bd("4.00"), true);
        return new GradeOutcome("F", bd("0.00"), false);
    }

    public BigDecimal calculatePercentage(BigDecimal obtained, BigDecimal maximum) {
        if (maximum == null || maximum.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return obtained.multiply(BigDecimal.valueOf(100))
                .divide(maximum, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateWeightedGpa(List<CreditGrade> entries) {
        BigDecimal totalCredits = BigDecimal.ZERO;
        BigDecimal weightedSum = BigDecimal.ZERO;
        for (CreditGrade e : entries) {
            if (e.credits() == null || e.credits().compareTo(BigDecimal.ZERO) <= 0) continue;
            totalCredits = totalCredits.add(e.credits());
            weightedSum = weightedSum.add(e.credits().multiply(e.gradePoint() == null ? BigDecimal.ZERO : e.gradePoint()));
        }
        if (totalCredits.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return weightedSum.divide(totalCredits, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal bd(String val) { return new BigDecimal(val); }

    public record GradeOutcome(String letter, BigDecimal gradePoint, boolean passing) {}
    public record CreditGrade(BigDecimal credits, BigDecimal gradePoint) {}
}
