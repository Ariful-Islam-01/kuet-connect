package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class StatusAndDeadlineFilterStrategy implements JobFilterStrategy {

    @Override
    public boolean supports(JobSearchFilterDto filter) {
        if (filter == null) {
            return false;
        }
        return filter.getStatus() != null || Boolean.TRUE.equals(filter.getActiveOnly());
    }

    @Override
    public Specification<Job> buildSpecification(JobSearchFilterDto filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            } else if (Boolean.TRUE.equals(filter.getActiveOnly())) {
                predicates.add(cb.equal(root.get("status"), JobStatus.OPEN));
            }

            if (Boolean.TRUE.equals(filter.getActiveOnly())) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("applicationDeadline"), LocalDate.now()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}

