package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.RoleRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.AdminUserService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public AdminUserServiceImpl(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<User> searchUsers(String keyword, RoleType roleType, UserStatus status, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("studentId"), "")), pattern)
                ));
            }

            if (roleType != null) {
                query.distinct(true);
                Join<User, Role> roleJoin = root.join("roles", JoinType.INNER);
                predicates.add(cb.equal(roleJoin.get("name"), roleType));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return userRepository.findAll(spec, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        return findUserOrThrow(userId);
    }

    @Override
    @Transactional
    public User toggleEnabled(Long targetUserId, Long currentAdminId) {
        User target = findUserOrThrow(targetUserId);
        boolean disabling = target.isEnabled();

        if (disabling) {
            if (target.getId().equals(currentAdminId)) {
                throw new BadRequestException("Administrators cannot disable their own account.");
            }
            ensureNotLastActiveAdmin(target, "Cannot disable the last active administrator account.");
        }

        target.setEnabled(!target.isEnabled());
        return userRepository.save(target);
    }

    @Override
    @Transactional
    public User updateUserStatus(Long targetUserId, UserStatus newStatus, Long currentAdminId) {
        if (newStatus == null) {
            throw new BadRequestException("Target user status is required.");
        }

        User target = findUserOrThrow(targetUserId);

        if (newStatus == UserStatus.SUSPENDED) {
            if (target.getId().equals(currentAdminId)) {
                throw new BadRequestException("Administrators cannot suspend their own account.");
            }
            ensureNotLastActiveAdmin(target, "Cannot suspend the last active administrator account.");
        }

        target.setStatus(newStatus);
        return userRepository.save(target);
    }

    @Override
    @Transactional
    public User toggleAdminRole(Long targetUserId, Long currentAdminId) {
        User target = findUserOrThrow(targetUserId);
        Role adminRole = roleRepository.findByName(RoleType.ROLE_ADMIN)
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_ADMIN not found in system roles."));

        boolean currentlyAdmin = hasAdminRole(target);
        if (currentlyAdmin) {
            if (target.getId().equals(currentAdminId)) {
                throw new BadRequestException("Administrators cannot remove their own administrative role.");
            }
            ensureNotLastActiveAdmin(target, "Cannot remove administrative role from the last active administrator.");
            target.removeRole(adminRole);
        } else {
            target.addRole(adminRole);
        }

        return userRepository.save(target);
    }

    @Override
    @Transactional(readOnly = true)
    public long countTotalUsers() {
        return userRepository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUsersByStatus(UserStatus status) {
        return userRepository.countByStatus(status);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }

    private boolean hasAdminRole(User user) {
        return user.getRoles().stream().anyMatch(role -> role.getName() == RoleType.ROLE_ADMIN);
    }

    private void ensureNotLastActiveAdmin(User target, String errorMessage) {
        if (hasAdminRole(target) && target.isEnabled() && target.getStatus() == UserStatus.ACTIVE) {
            long activeAdmins = userRepository.countByRoleNameAndEnabledTrueAndStatus(RoleType.ROLE_ADMIN, UserStatus.ACTIVE);
            if (activeAdmins <= 1) {
                throw new BadRequestException(errorMessage);
            }
        }
    }
}
