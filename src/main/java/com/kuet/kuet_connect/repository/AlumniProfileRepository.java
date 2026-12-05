package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.AlumniProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlumniProfileRepository extends JpaRepository<AlumniProfile, Long>, JpaSpecificationExecutor<AlumniProfile> {
    Optional<AlumniProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    Page<AlumniProfile> findByVerifiedTrue(Pageable pageable);
    long countByVerifiedTrue();
    long countByVerifiedFalse();

    @Query("""
            SELECT COALESCE(NULLIF(TRIM(u.department), ''), 'UNSPECIFIED') AS dept,
                   COUNT(ap),
                   SUM(CASE WHEN ap.verified = true THEN 1 ELSE 0 END),
                   SUM(CASE WHEN ap.verified = false THEN 1 ELSE 0 END)
            FROM AlumniProfile ap
            JOIN ap.user u
            GROUP BY COALESCE(NULLIF(TRIM(u.department), ''), 'UNSPECIFIED')
            ORDER BY COUNT(ap) DESC, dept ASC
            """)
    List<Object[]> countAlumniByDepartment();
}
