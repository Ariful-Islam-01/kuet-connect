package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class KeywordFilterStrategy implements JobFilterStrategy {

    @Override
    public boolean supports(JobSearchFilterDto filter) {
        return filter != null && filter.getKeyword() != null && !filter.getKeyword().isBlank();
    }

    @Override
    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(root.get("description")), pattern),
                cb.like(cb.lower(root.get("companyName")), pattern)
        );
    }
}

