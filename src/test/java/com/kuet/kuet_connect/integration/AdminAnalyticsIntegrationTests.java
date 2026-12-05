package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PrivacyLevel;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.RoleRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AdminAnalyticsIntegrationTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AlumniProfileRepository alumniProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User admin;
    private User student;
    private User alumni;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        admin = createUser("Analytics Admin", "analytics.admin@kuet.ac.bd", null, "CSE", RoleType.ROLE_ADMIN);
        student = createUser("Analytics Student", "analytics.student@kuet.ac.bd", "2107991", "CSE", RoleType.ROLE_STUDENT);
        alumni = createAlumni("Analytics Alumni", "analytics.alumni@kuet.ac.bd", "1707991", "EEE", true);
        createAlumni("Analytics Alumni 2", "analytics.alumni2@kuet.ac.bd", "1707992", "EEE", false);
    }

    @Test
    @DisplayName("ROLE_ADMIN can fetch department-wise alumni analytics JSON")
    void adminCanFetchDepartmentAnalytics() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/departments")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.totalAlumni", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.departments", not(empty())))
                .andExpect(jsonPath("$.departments[?(@.departmentCode == 'EEE')].departmentName",
                        hasItem("Electrical and Electronic Engineering")))
                .andExpect(jsonPath("$.departments[?(@.departmentCode == 'EEE')].totalAlumni", hasItem(2)))
                .andExpect(jsonPath("$.departments[?(@.departmentCode == 'EEE')].verifiedAlumni", hasItem(1)))
                .andExpect(jsonPath("$.departments[?(@.departmentCode == 'EEE')].unverifiedAlumni", hasItem(1)))
                .andExpect(jsonPath("$.chartLabels", hasItem("EEE")))
                .andExpect(jsonPath("$.chartColors", not(empty())));
    }

    @Test
    @DisplayName("Students, alumni, and unauthenticated guests cannot access admin analytics API")
    void nonAdminCannotAccessDepartmentAnalytics() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/departments")
                        .with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/analytics/departments")
                        .with(user(new CustomUserDetails(alumni))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/analytics/departments"))
                .andExpect(status().is3xxRedirection());
    }

    private User createUser(String name, String email, String studentId, String department, RoleType roleType) {
        Role role = roleRepository.findByName(roleType)
                .orElseGet(() -> roleRepository.save(new Role(roleType)));

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setStudentId(studentId);
        user.setDepartment(department);
        user.setStatus(UserStatus.ACTIVE);
        user.setEnabled(true);
        user.addRole(role);
        return userRepository.save(user);
    }

    private User createAlumni(String name, String email, String studentId, String department, boolean verified) {
        User user = createUser(name, email, studentId, department, RoleType.ROLE_ALUMNI);
        AlumniProfile profile = new AlumniProfile();
        profile.setUser(user);
        profile.setBatch("2k17");
        profile.setPassingYear(2022);
        profile.setPrivacyLevel(PrivacyLevel.PUBLIC);
        profile.setVerified(verified);
        alumniProfileRepository.save(profile);
        return user;
    }
}
