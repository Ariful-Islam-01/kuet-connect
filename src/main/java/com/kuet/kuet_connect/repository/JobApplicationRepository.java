package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByJobIdAndStudentId(Long jobId, Long studentId);

    boolean existsByJobId(Long jobId);

    Page<JobApplication> findByJobIdOrderByAppliedAtDesc(Long jobId, Pageable pageable);

    Page<JobApplication> findByStudentIdOrderByAppliedAtDesc(Long studentId, Pageable pageable);

    long countByJobId(Long jobId);
}

