package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.AlumniProfileUpdateDto;
import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.AlumniProfileService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AlumniProfileServiceImpl implements AlumniProfileService {

    private final AlumniProfileRepository alumniProfileRepository;
    private final UserRepository userRepository;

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
    @Transactional
    public AlumniProfile updateProfile(Long userId, AlumniProfileUpdateDto dto) {
        AlumniProfile profile = alumniProfileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
                    AlumniProfile newProfile = new AlumniProfile();
                    newProfile.setUser(user);
                    return newProfile;
                });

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

        return alumniProfileRepository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlumniProfile> searchAlumni(String department, String batch, String company, String keyword) {
        Specification<AlumniProfile> spec = (root, query, cb) -> {
            Join<AlumniProfile, User> userJoin = root.join("user", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();

            if (department != null && !department.isBlank()) {
                predicates.add(cb.equal(cb.lower(userJoin.get("department")), department.trim().toLowerCase()));
            }
            if (batch != null && !batch.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("batch")), "%" + batch.trim().toLowerCase() + "%"));
            }
            if (company != null && !company.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("currentCompany")), "%" + company.trim().toLowerCase() + "%"));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate nameMatch = cb.like(cb.lower(userJoin.get("fullName")), pattern);
                Predicate designationMatch = cb.like(cb.lower(root.get("currentDesignation")), pattern);
                Predicate companyMatch = cb.like(cb.lower(root.get("currentCompany")), pattern);
                predicates.add(cb.or(nameMatch, designationMatch, companyMatch));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return alumniProfileRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "passingYear"));
    }
}
