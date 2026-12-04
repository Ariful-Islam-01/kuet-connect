package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import com.kuet.kuet_connect.event.AlumniVerificationStatusChangedEvent;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.AlumniVerificationRequestRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.AlumniVerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AlumniVerificationServiceImpl implements AlumniVerificationService {

    private final AlumniVerificationRequestRepository requestRepository;
    private final UserRepository userRepository;
    private ApplicationEventPublisher eventPublisher;

    public AlumniVerificationServiceImpl(AlumniVerificationRequestRepository requestRepository,
                                         UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
    }

    @Autowired(required = false)
    public void setEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AlumniVerificationRequest submitVerificationRequest(Long userId, String studentId, String documentUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (documentUrl == null || documentUrl.isBlank()) {
            throw new BadRequestException("Supporting document URL is required for verification.");
        }

        AlumniVerificationRequest request = new AlumniVerificationRequest();
        request.setUser(user);
        request.setStudentId(studentId != null && !studentId.isBlank() ? studentId.trim() : user.getStudentId());
        request.setDocumentUrl(documentUrl.trim());
        request.setStatus(VerificationStatus.PENDING);
        request.setSubmittedAt(LocalDateTime.now());

        return requestRepository.save(request);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlumniVerificationRequest> getLatestRequest(Long userId) {
        return requestRepository.findTopByUserIdOrderBySubmittedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlumniVerificationRequest> getPendingRequests() {
        return requestRepository.findByStatusOrderBySubmittedAtDesc(VerificationStatus.PENDING);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AlumniVerificationRequest> getPendingRequests(Pageable pageable) {
        return requestRepository.findByStatusOrderBySubmittedAtDesc(VerificationStatus.PENDING, pageable);
    }

    @Override
    @Transactional
    public AlumniVerificationRequest approveRequest(Long requestId, Long adminUserId) {
        AlumniVerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Verification request not found with ID: " + requestId));

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found: " + adminUserId));

        request.setStatus(VerificationStatus.APPROVED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(admin);

        // Update the alumni profile's verified flag
        User alumniUser = request.getUser();
        if (alumniUser.getAlumniProfile() != null) {
            alumniUser.getAlumniProfile().setVerified(true);
        }

        AlumniVerificationRequest saved = requestRepository.save(request);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new AlumniVerificationStatusChangedEvent(
                    alumniUser, VerificationStatus.APPROVED, null));
        }
        return saved;
    }

    @Override
    @Transactional
    public AlumniVerificationRequest rejectRequest(Long requestId, String reason, Long adminUserId) {
        AlumniVerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Verification request not found with ID: " + requestId));

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found: " + adminUserId));

        request.setStatus(VerificationStatus.REJECTED);
        request.setRejectionReason(reason != null && !reason.isBlank() ? reason.trim() : "Documents could not be verified with university records.");
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(admin);

        // Keep alumni profile as unverified
        User alumniUser = request.getUser();
        if (alumniUser.getAlumniProfile() != null) {
            alumniUser.getAlumniProfile().setVerified(false);
        }

        AlumniVerificationRequest saved = requestRepository.save(request);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new AlumniVerificationStatusChangedEvent(
                    alumniUser, VerificationStatus.REJECTED, request.getRejectionReason()));
        }
        return saved;
    }
}
