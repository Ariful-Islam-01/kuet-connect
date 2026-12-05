package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.service.strategy.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JobSearchStrategyTest {

    private final KeywordFilterStrategy keywordStrategy = new KeywordFilterStrategy();
    private final LocationFilterStrategy locationStrategy = new LocationFilterStrategy();
    private final EmploymentTypeFilterStrategy employmentTypeStrategy = new EmploymentTypeFilterStrategy();
    private final CompanyFilterStrategy companyStrategy = new CompanyFilterStrategy();
    private final StatusAndDeadlineFilterStrategy statusAndDeadlineStrategy = new StatusAndDeadlineFilterStrategy();

    private final JobSearchStrategyContext context = new JobSearchStrategyContext(List.of(
            keywordStrategy,
            locationStrategy,
            employmentTypeStrategy,
            companyStrategy,
            statusAndDeadlineStrategy
    ));

    @Test
    @DisplayName("Individual strategies report supports() accurately for null, blank, and populated filters")
    void strategySupportsChecks() {
        JobSearchFilterDto empty = new JobSearchFilterDto();
        empty.setActiveOnly(false);

        assertFalse(keywordStrategy.supports(empty));
        assertFalse(locationStrategy.supports(empty));
        assertFalse(employmentTypeStrategy.supports(empty));
        assertFalse(companyStrategy.supports(empty));
        assertFalse(statusAndDeadlineStrategy.supports(empty));

        JobSearchFilterDto populated = new JobSearchFilterDto();
        populated.setKeyword("  Java  ");
        populated.setLocation("Dhaka");
        populated.setEmploymentType(EmploymentType.INTERNSHIP);
        populated.setCompany("Google");
        populated.setStatus(JobStatus.OPEN);
        populated.setActiveOnly(true);

        assertTrue(keywordStrategy.supports(populated));
        assertTrue(locationStrategy.supports(populated));
        assertTrue(employmentTypeStrategy.supports(populated));
        assertTrue(companyStrategy.supports(populated));
        assertTrue(statusAndDeadlineStrategy.supports(populated));
    }

    @Test
    @DisplayName("JobSearchStrategyContext builds combined specification when multiple filters are active")
    @SuppressWarnings("unchecked")
    void contextCombinesMultipleStrategies() {
        JobSearchFilterDto filter = new JobSearchFilterDto();
        filter.setKeyword("Engineer");
        filter.setLocation("Dhaka");
        filter.setEmploymentType(EmploymentType.FULL_TIME);
        filter.setCompany("Tech");
        filter.setStatus(JobStatus.OPEN);
        filter.setActiveOnly(true);

        Specification<Job> spec = context.buildSpecification(filter);
        assertNotNull(spec);

        Root<Job> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Predicate dummyPredicate = mock(Predicate.class);

        when(cb.lower(any())).thenReturn(mock(jakarta.persistence.criteria.Expression.class));
        when(cb.like(any(), anyString())).thenReturn(dummyPredicate);
        when(cb.equal(any(), any())).thenReturn(dummyPredicate);
        when(cb.greaterThanOrEqualTo(any(), any(java.time.LocalDate.class))).thenReturn(dummyPredicate);
        when(cb.or(any(Predicate[].class))).thenReturn(dummyPredicate);
        when(cb.or(any(Predicate.class), any(Predicate.class), any(Predicate.class))).thenReturn(dummyPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(dummyPredicate);
        when(cb.and(any(Predicate.class), any(Predicate.class))).thenReturn(dummyPredicate);

        Predicate result = spec.toPredicate(root, query, cb);
        assertNotNull(result);
    }

    @Test
    @DisplayName("Context handles null filter safely using default activeOnly=true")
    void contextHandlesNullFilter() {
        Specification<Job> spec = context.buildSpecification(null);
        assertNotNull(spec);
    }
}

