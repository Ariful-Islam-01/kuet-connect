package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class EmploymentTypeFilterStrategy implements JobFilterStrategy {

    @Override
    public boolean supports(JobSearchFilterDto filter) {
        return filter != null && filter.getEmploymentType() != null;
    }

    @Override
    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        return (root, query, cb) -> cb.equal(root.get("employmentType"), filter.getEmploymentType());
    }
}

