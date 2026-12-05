package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.*;
import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PrivacyLevel;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.RoleRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           AlumniProfileRepository alumniProfileRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.alumniProfileRepository = alumniProfileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public User registerStudent(StudentRegisterDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("An account with email " + dto.getEmail() + " already exists.");
        }
        if (userRepository.existsByStudentId(dto.getStudentId())) {
            throw new IllegalArgumentException("Student ID " + dto.getStudentId() + " is already registered.");
        }

        Role studentRole = roleRepository.findByName(RoleType.ROLE_STUDENT)
                .orElseThrow(() -> new IllegalStateException("ROLE_STUDENT not initialized"));

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setStudentId(dto.getStudentId().trim());
        user.setDepartment(dto.getDepartment().trim().toUpperCase());
        user.setStatus(UserStatus.ACTIVE);
        user.setEnabled(true);
        user.addRole(studentRole);

        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User registerAlumni(AlumniRegisterDto dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("An account with email " + dto.getEmail() + " already exists.");
        }
        if (userRepository.existsByStudentId(dto.getStudentId())) {
            throw new IllegalArgumentException("Student ID " + dto.getStudentId() + " is already registered.");
        }

        Role alumniRole = roleRepository.findByName(RoleType.ROLE_ALUMNI)
                .orElseThrow(() -> new IllegalStateException("ROLE_ALUMNI not initialized"));

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setStudentId(dto.getStudentId().trim());
        user.setDepartment(dto.getDepartment().trim().toUpperCase());
        user.setStatus(UserStatus.ACTIVE);
        user.setEnabled(true);
        user.addRole(alumniRole);

        AlumniProfile profile = new AlumniProfile();
        profile.setUser(user);
        profile.setPassingYear(dto.getPassingYear());
        profile.setBatch(dto.getBatch().trim());
        profile.setCurrentDesignation(dto.getCurrentDesignation() != null ? dto.getCurrentDesignation().trim() : null);
        profile.setCurrentCompany(dto.getCurrentCompany() != null ? dto.getCurrentCompany().trim() : null);
        profile.setPrivacyLevel(PrivacyLevel.PUBLIC);
        profile.setVerified(false);

        user.setAlumniProfile(profile);

        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByStudentId(String studentId) {
        return userRepository.existsByStudentId(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));
        return UserProfileDto.fromEntity(user);
    }

    @Override
    @Transactional
    public void updateUserProfile(Long userId, UserProfileUpdateDto dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        user.setFullName(dto.getFullName().trim());

        AlumniProfile profile = user.getAlumniProfile();
        if (profile != null) {
            if (dto.getPhoneNumber() != null) profile.setPhoneNumber(dto.getPhoneNumber().trim());
            if (dto.getLocation() != null) profile.setLocation(dto.getLocation().trim());
            if (dto.getBio() != null) profile.setBio(dto.getBio().trim());
            if (dto.getCurrentDesignation() != null) profile.setCurrentDesignation(dto.getCurrentDesignation().trim());
            if (dto.getCurrentCompany() != null) profile.setCurrentCompany(dto.getCurrentCompany().trim());
            if (dto.getIndustry() != null) profile.setIndustry(dto.getIndustry().trim());
            if (dto.getLinkedinUrl() != null) profile.setLinkedinUrl(dto.getLinkedinUrl().trim());
            if (dto.getGithubUrl() != null) profile.setGithubUrl(dto.getGithubUrl().trim());
        }

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordDto dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Current password does not match our records.");
        }

        if (!dto.getNewPassword().equals(dto.getConfirmNewPassword())) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }

        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            throw new IllegalArgumentException("New password cannot be the same as the current password.");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
    }
}
