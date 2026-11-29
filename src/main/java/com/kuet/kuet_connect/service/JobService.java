package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.JobRequestDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface JobService {

    JobResponseDto createJob(JobRequestDto dto);

    JobResponseDto updateJob(Long id, JobRequestDto dto);

    JobResponseDto getJobById(Long id);

    JobRequestDto getJobForEdit(Long id);

    Page<JobResponseDto> searchJobs(JobSearchFilterDto filter, Pageable pageable);

    Page<JobResponseDto> getMyPostedJobs(Pageable pageable);

    JobResponseDto closeJob(Long id);

    void deleteJob(Long id);
}

