package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class CompanyFilterStrategy implements JobFilterStrategy {

    @Override
    public boolean supports(JobSearchFilterDto filter) {
        return filter != null && filter.getCompany() != null && !filter.getCompany().isBlank();
    }

    @Override
    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        String pattern = "%" + filter.getCompany().trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("companyName")), pattern);
    }
}

