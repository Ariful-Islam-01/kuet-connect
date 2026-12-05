package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface AlumniVerificationService {
    AlumniVerificationRequest submitVerificationRequest(Long userId, String studentId, String documentUrl);
    Optional<AlumniVerificationRequest> getLatestRequest(Long userId);
    List<AlumniVerificationRequest> getPendingRequests();
    Page<AlumniVerificationRequest> getPendingRequests(Pageable pageable);
    AlumniVerificationRequest approveRequest(Long requestId, Long adminUserId);
    AlumniVerificationRequest rejectRequest(Long requestId, String reason, Long adminUserId);
}
