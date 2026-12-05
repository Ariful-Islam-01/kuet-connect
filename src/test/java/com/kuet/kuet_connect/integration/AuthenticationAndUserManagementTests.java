package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.dto.AlumniRegisterDto;
import com.kuet.kuet_connect.dto.ChangePasswordDto;
import com.kuet.kuet_connect.dto.StudentRegisterDto;
import com.kuet.kuet_connect.dto.UserProfileUpdateDto;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AuthenticationAndUserManagementTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("1. Student registration registers user with BCrypt password and ROLE_STUDENT")
    void testStudentRegistration() {
        StudentRegisterDto dto = new StudentRegisterDto();
        dto.setFullName("Sadman Sakib");
        dto.setEmail("sakib.2007001@kuet.ac.bd");
        dto.setPassword("SecretPass123");
        dto.setConfirmPassword("SecretPass123");
        dto.setStudentId("2007001");
        dto.setDepartment("CSE");

        User registered = userService.registerStudent(dto);

        assertNotNull(registered.getId());
        assertEquals("sakib.2007001@kuet.ac.bd", registered.getEmail());
        assertTrue(passwordEncoder.matches("SecretPass123", registered.getPassword()));
        assertTrue(registered.getPassword().startsWith("$2a$") || registered.getPassword().startsWith("$2b$"));
        assertTrue(registered.getRoles().stream().anyMatch(r -> r.getName() == RoleType.ROLE_STUDENT));
    }

    @Test
    @DisplayName("2. Alumni registration registers user with profile and unverified status")
    void testAlumniRegistration() {
        AlumniRegisterDto dto = new AlumniRegisterDto();
        dto.setFullName("Nafis Imtiaz");
        dto.setEmail("nafis.alumni@kuet.ac.bd");
        dto.setPassword("AlumniPass99");
        dto.setConfirmPassword("AlumniPass99");
        dto.setStudentId("1507088");
        dto.setDepartment("EEE");
        dto.setBatch("2k15");
        dto.setPassingYear(2020);
        dto.setCurrentCompany("Intel");
        dto.setCurrentDesignation("Silicon Engineer");

        User registered = userService.registerAlumni(dto);

        assertNotNull(registered.getId());
        assertNotNull(registered.getAlumniProfile());
        assertEquals("Intel", registered.getAlumniProfile().getCurrentCompany());
        assertFalse(registered.getAlumniProfile().isVerified());
        assertTrue(registered.getRoles().stream().anyMatch(r -> r.getName() == RoleType.ROLE_ALUMNI));
    }

    @Test
    @DisplayName("3. Duplicate email registration is prevented")
    void testDuplicateEmailValidation() {
        StudentRegisterDto dto1 = new StudentRegisterDto();
        dto1.setFullName("Original User");
        dto1.setEmail("duplicate.test@kuet.ac.bd");
        dto1.setPassword("Pass123");
        dto1.setConfirmPassword("Pass123");
        dto1.setStudentId("1907001");
        dto1.setDepartment("ME");
        userService.registerStudent(dto1);

        StudentRegisterDto dto2 = new StudentRegisterDto();
        dto2.setFullName("Duplicate User");
        dto2.setEmail("duplicate.test@kuet.ac.bd");
        dto2.setPassword("Pass456");
        dto2.setConfirmPassword("Pass456");
        dto2.setStudentId("1907002");
        dto2.setDepartment("ME");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> userService.registerStudent(dto2));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    @DisplayName("4. Authentication: Correct and incorrect credentials login flow")
    void testLoginFlow() throws Exception {
        // Correct credentials -> redirects to default success url "/"
        mockMvc.perform(formLogin("/login").user("email", "admin@kuet.ac.bd").password("password", "admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        // Incorrect password -> redirects to "/login?error=true"
        mockMvc.perform(formLogin("/login").user("email", "admin@kuet.ac.bd").password("password", "wrongPassword"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    @DisplayName("5. Secure logout invalidates session")
    void testLogout() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }

    @Test
    @DisplayName("6. Role-Based Access Control (RBAC): Public, Student, Alumni, and Admin route restrictions")
    void testRoleBasedAccessControl() throws Exception {
        // Guests (unauthenticated) can access public routes
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/alumni/directory"))
                .andExpect(status().isOk());

        // Guests attempting protected URLs are redirected to login
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    @WithMockUser(username = "student@kuet.ac.bd", roles = {"STUDENT"})
    @DisplayName("7. Student authorization: student can view student portal but denied admin portal")
    void testStudentPermissions() throws Exception {
        // Student can access student portal
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk());

        // Student cannot access admin portal (yields 403 / access denied)
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@kuet.ac.bd", roles = {"ADMIN"})
    @DisplayName("8. Admin authorization: admin can access admin dashboard")
    void testAdminPermissions() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("9. Secure Password Change and Profile Update")
    void testPasswordChangeAndProfileUpdate() {
        StudentRegisterDto dto = new StudentRegisterDto();
        dto.setFullName("Tamim Iqbal");
        dto.setEmail("tamim@kuet.ac.bd");
        dto.setPassword("InitialPass1");
        dto.setConfirmPassword("InitialPass1");
        dto.setStudentId("2107055");
        dto.setDepartment("CE");
        User user = userService.registerStudent(dto);

        // Change password securely
        ChangePasswordDto passDto = new ChangePasswordDto();
        passDto.setCurrentPassword("InitialPass1");
        passDto.setNewPassword("UpdatedPass2");
        passDto.setConfirmNewPassword("UpdatedPass2");

        userService.changePassword(user.getId(), passDto);

        User updatedUser = userRepository.findById(user.getId()).orElseThrow();
        assertTrue(passwordEncoder.matches("UpdatedPass2", updatedUser.getPassword()));
        assertFalse(passwordEncoder.matches("InitialPass1", updatedUser.getPassword()));

        // Profile update
        UserProfileUpdateDto updateDto = new UserProfileUpdateDto();
        updateDto.setFullName("Tamim Iqbal Updated");
        updateDto.setPhoneNumber("+8801700000000");
        updateDto.setLocation("Khulna");

        userService.updateUserProfile(user.getId(), updateDto);
        User finalUser = userRepository.findById(user.getId()).orElseThrow();
        assertEquals("Tamim Iqbal Updated", finalUser.getFullName());
    }
}
