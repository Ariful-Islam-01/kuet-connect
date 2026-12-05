package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JobSearchStrategyContext {

    private final List<JobFilterStrategy> strategies;

    public JobSearchStrategyContext(List<JobFilterStrategy> strategies) {
        this.strategies = strategies;
    }

    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        JobSearchFilterDto effectiveFilter = filter != null ? filter : new JobSearchFilterDto();

        List<Specification<Job>> specs = strategies.stream()
                .filter(strategy -> strategy.supports(effectiveFilter))
                .map(strategy -> strategy.buildSpecification(effectiveFilter))
                .toList();

        if (specs.isEmpty()) {
            return (root, query, cb) -> cb.conjunction();
        }
        return Specification.allOf(specs);
    }
}

