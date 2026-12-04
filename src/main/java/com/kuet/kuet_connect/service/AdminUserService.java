package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminUserService {

    Page<User> searchUsers(String keyword, RoleType roleType, UserStatus status, Pageable pageable);

    User getUserById(Long userId);

    User toggleEnabled(Long targetUserId, Long currentAdminId);

    User updateUserStatus(Long targetUserId, UserStatus newStatus, Long currentAdminId);

    User toggleAdminRole(Long targetUserId, Long currentAdminId);

    long countTotalUsers();

    long countUsersByStatus(UserStatus status);
}
