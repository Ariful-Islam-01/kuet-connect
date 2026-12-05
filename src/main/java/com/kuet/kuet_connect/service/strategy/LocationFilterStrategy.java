package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class LocationFilterStrategy implements JobFilterStrategy {

    @Override
    public boolean supports(JobSearchFilterDto filter) {
        return filter != null && filter.getLocation() != null && !filter.getLocation().isBlank();
    }

    @Override
    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        String pattern = "%" + filter.getLocation().trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("location")), pattern);
    }
}

