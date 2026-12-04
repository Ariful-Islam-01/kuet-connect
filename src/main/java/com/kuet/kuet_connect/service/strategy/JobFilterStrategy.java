package com.kuet.kuet_connect.service.strategy;

import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import org.springframework.data.jpa.domain.Specification;

public interface JobFilterStrategy {

    boolean supports(JobSearchFilterDto filter);

    Specification<Job> buildSpecification(JobSearchFilterDto filter);
}

