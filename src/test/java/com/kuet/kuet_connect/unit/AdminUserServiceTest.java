package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.RoleRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.impl.AdminUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    private AdminUserServiceImpl adminUserService;

    private User adminUser;
    private User otherAdmin;
    private User studentUser;
    private Role adminRole;
    private Role studentRole;

    @BeforeEach
    void setUp() {
        adminUserService = new AdminUserServiceImpl(userRepository, roleRepository);
        adminRole = new Role(RoleType.ROLE_ADMIN);
        studentRole = new Role(RoleType.ROLE_STUDENT);

        adminUser = new User();
        adminUser.setId(1L);
        adminUser.setFullName("Primary Admin");
        adminUser.setEmail("admin1@kuet.ac.bd");
        adminUser.setStatus(UserStatus.ACTIVE);
        adminUser.setEnabled(true);
        adminUser.addRole(adminRole);

        otherAdmin = new User();
        otherAdmin.setId(2L);
        otherAdmin.setFullName("Secondary Admin");
        otherAdmin.setEmail("admin2@kuet.ac.bd");
        otherAdmin.setStatus(UserStatus.ACTIVE);
        otherAdmin.setEnabled(true);
        otherAdmin.addRole(adminRole);

        studentUser = new User();
        studentUser.setId(3L);
        studentUser.setFullName("Student One");
        studentUser.setEmail("student1@kuet.ac.bd");
        studentUser.setStatus(UserStatus.ACTIVE);
        studentUser.setEnabled(true);
        studentUser.addRole(studentRole);
    }

    @Test
    @DisplayName("getUserById throws ResourceNotFoundException for invalid ID")
    void getUserByIdThrowsWhenMissing() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> adminUserService.getUserById(999L));
    }

    @Test
    @DisplayName("Admin can enable/disable and suspend/activate ordinary users")
    void adminCanToggleEnabledAndStatusForStudent() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(studentUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User disabled = adminUserService.toggleEnabled(3L, 1L);
        assertFalse(disabled.isEnabled());

        User reEnabled = adminUserService.toggleEnabled(3L, 1L);
        assertTrue(reEnabled.isEnabled());

        User suspended = adminUserService.updateUserStatus(3L, UserStatus.SUSPENDED, 1L);
        assertEquals(UserStatus.SUSPENDED, suspended.getStatus());

        User activated = adminUserService.updateUserStatus(3L, UserStatus.ACTIVE, 1L);
        assertEquals(UserStatus.ACTIVE, activated.getStatus());
    }

    @Test
    @DisplayName("Admin cannot disable, suspend, or demote their own account")
    void selfLockoutAndDemotionPrevented() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(roleRepository.findByName(RoleType.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));

        assertThrows(BadRequestException.class, () -> adminUserService.toggleEnabled(1L, 1L));
        assertThrows(BadRequestException.class, () -> adminUserService.updateUserStatus(1L, UserStatus.SUSPENDED, 1L));
        assertThrows(BadRequestException.class, () -> adminUserService.toggleAdminRole(1L, 1L));
    }

    @Test
    @DisplayName("Last active administrator cannot be disabled, suspended, or demoted by another admin")
    void lastActiveAdminProtected() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherAdmin));
        when(roleRepository.findByName(RoleType.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));
        when(userRepository.countByRoleNameAndEnabledTrueAndStatus(RoleType.ROLE_ADMIN, UserStatus.ACTIVE))
                .thenReturn(1L);

        assertThrows(BadRequestException.class, () -> adminUserService.toggleEnabled(2L, 1L));
        assertThrows(BadRequestException.class, () -> adminUserService.updateUserStatus(2L, UserStatus.SUSPENDED, 1L));
        assertThrows(BadRequestException.class, () -> adminUserService.toggleAdminRole(2L, 1L));
    }

    @Test
    @DisplayName("Admin can demote another admin when multiple active admins exist")
    void canDemoteOtherAdminWhenMultipleActiveAdminsExist() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherAdmin));
        when(roleRepository.findByName(RoleType.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));
        when(userRepository.countByRoleNameAndEnabledTrueAndStatus(RoleType.ROLE_ADMIN, UserStatus.ACTIVE))
                .thenReturn(2L);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User demoted = adminUserService.toggleAdminRole(2L, 1L);
        assertFalse(demoted.getRoles().stream().anyMatch(r -> r.getName() == RoleType.ROLE_ADMIN));
    }
}
