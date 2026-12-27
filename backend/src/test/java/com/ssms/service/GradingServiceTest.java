package com.ssms.service;

import com.ssms.repository.GradingRuleRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GradingServiceTest {
    private final GradingRuleRepository repo = Mockito.mock(GradingRuleRepository.class);
    private final GradingService service = new GradingService(repo);

    @Test
    void calculatesPercentageAccurately() {
        assertEquals(new BigDecimal("85.50"), service.calculatePercentage(new BigDecimal("171"), new BigDecimal("200")));
        assertEquals(BigDecimal.ZERO, service.calculatePercentage(new BigDecimal("10"), BigDecimal.ZERO));
    }

    @Test
    void resolvesDefaultGradesAndAbsent() {
        Mockito.when(repo.findByInstitutionIdOrderByMinPercentageDesc(1L)).thenReturn(List.of());
        assertEquals("O", service.resolveGrade(1L, new BigDecimal("94"), false).letter());
        assertEquals("A+", service.resolveGrade(1L, new BigDecimal("82"), false).letter());
        assertEquals("F", service.resolveGrade(1L, new BigDecimal("35"), false).letter());
        assertFalse(service.resolveGrade(1L, new BigDecimal("35"), false).passing());
        assertEquals("AB", service.resolveGrade(1L, new BigDecimal("90"), true).letter());
    }

    @Test
    void calculatesWeightedSgpaCorrectly() {
        BigDecimal sgpa = service.calculateWeightedGpa(List.of(
                new GradingService.CreditGrade(new BigDecimal("4.0"), new BigDecimal("9.0")),
                new GradingService.CreditGrade(new BigDecimal("4.0"), new BigDecimal("8.0")),
                new GradingService.CreditGrade(new BigDecimal("2.0"), new BigDecimal("10.0"))
        ));
        assertEquals(new BigDecimal("8.80"), sgpa);
    }
}
