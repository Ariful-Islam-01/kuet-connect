package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.AlumniProfileUpdateDto;
import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PrivacyLevel;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.AlumniProfileService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class AlumniProfileServiceImpl implements AlumniProfileService {

    private final AlumniProfileRepository alumniProfileRepository;
    private final UserRepository userRepository;

    private static final List<String> DEPARTMENTS = Arrays.asList(
            "CSE", "EEE", "ME", "CE", "ECE", "BME", "MSE", "IPE", "TE", "LE", "URP", "BECM"
    );

    public AlumniProfileServiceImpl(AlumniProfileRepository alumniProfileRepository,
                                    UserRepository userRepository) {
        this.alumniProfileRepository = alumniProfileRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AlumniProfile getProfileByUserId(Long userId) {
        return alumniProfileRepository.findByUserId(userId).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public AlumniProfile getProfileById(Long id) {
        return alumniProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alumni profile not found with ID: " + id));
    }

    @Override
    @Transactional
    public AlumniProfile createProfile(Long userId, AlumniProfileUpdateDto dto) {
        if (alumniProfileRepository.existsByUserId(userId)) {
            throw new BadRequestException("Alumni profile already exists for user ID: " + userId);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        AlumniProfile profile = new AlumniProfile();
        profile.setUser(user);
        profile.setVerified(false);
        profile.setPrivacyLevel(dto.getPrivacyLevel() != null ? dto.getPrivacyLevel() : PrivacyLevel.PUBLIC);
        applyDtoToProfile(profile, dto);

        return alumniProfileRepository.save(profile);
    }

    @Override
    @Transactional
    public AlumniProfile updateProfile(Long userId, AlumniProfileUpdateDto dto) {
        AlumniProfile profile = alumniProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
                    AlumniProfile newProfile = new AlumniProfile();
                    newProfile.setUser(user);
                    newProfile.setVerified(false);
                    return newProfile;
                });

        applyDtoToProfile(profile, dto);
        return alumniProfileRepository.save(profile);
    }

    private void applyDtoToProfile(AlumniProfile profile, AlumniProfileUpdateDto dto) {
        if (dto.getPassingYear() != null) profile.setPassingYear(dto.getPassingYear());
        if (dto.getBatch() != null) profile.setBatch(dto.getBatch().trim());
        if (dto.getDegree() != null) profile.setDegree(dto.getDegree().trim());
        if (dto.getCurrentDesignation() != null) profile.setCurrentDesignation(dto.getCurrentDesignation().trim());
        if (dto.getCurrentCompany() != null) profile.setCurrentCompany(dto.getCurrentCompany().trim());
        if (dto.getIndustry() != null) profile.setIndustry(dto.getIndustry().trim());
        if (dto.getLocation() != null) profile.setLocation(dto.getLocation().trim());
        if (dto.getPhoneNumber() != null) profile.setPhoneNumber(dto.getPhoneNumber().trim());
        if (dto.getLinkedinUrl() != null) profile.setLinkedinUrl(dto.getLinkedinUrl().trim());
        if (dto.getGithubUrl() != null) profile.setGithubUrl(dto.getGithubUrl().trim());
        if (dto.getBio() != null) profile.setBio(dto.getBio().trim());
        if (dto.getPrivacyLevel() != null) profile.setPrivacyLevel(dto.getPrivacyLevel());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AlumniProfile> searchAlumni(String name, String department, Integer passingYear, String company, Boolean verifiedOnly, Pageable pageable) {
        Specification<AlumniProfile> spec = (root, query, cb) -> {
            Join<AlumniProfile, User> userJoin = root.join("user", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();

            if (name != null && !name.isBlank()) {
                predicates.add(cb.like(cb.lower(userJoin.get("fullName")), "%" + name.trim().toLowerCase() + "%"));
            }
            if (department != null && !department.isBlank()) {
                predicates.add(cb.equal(cb.lower(userJoin.get("department")), department.trim().toLowerCase()));
            }
            if (passingYear != null) {
                predicates.add(cb.equal(root.get("passingYear"), passingYear));
            }
            if (company != null && !company.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("currentCompany")), "%" + company.trim().toLowerCase() + "%"));
            }
            if (verifiedOnly != null && verifiedOnly) {
                predicates.add(cb.isTrue(root.get("verified")));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return alumniProfileRepository.findAll(spec, pageable);
    }

    @Override
    public List<String> getAvailableDepartments() {
        return DEPARTMENTS;
    }
}
