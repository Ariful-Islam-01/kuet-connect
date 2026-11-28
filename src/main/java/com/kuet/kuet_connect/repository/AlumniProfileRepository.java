package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.AlumniProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AlumniProfileRepository extends JpaRepository<AlumniProfile, Long>, JpaSpecificationExecutor<AlumniProfile> {
    Optional<AlumniProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    Page<AlumniProfile> findByVerifiedTrue(Pageable pageable);
}
