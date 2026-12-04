package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    Page<Job> findByPostedByIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    long countByStatus(JobStatus status);
}

