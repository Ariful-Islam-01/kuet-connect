package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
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
class AdminDashboardIntegrationTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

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

        admin = createUser("Dash Admin", "dash.admin@kuet.ac.bd", null, "CSE", RoleType.ROLE_ADMIN);
        student = createUser("Dash Student", "dash.student@kuet.ac.bd", "2107771", "CSE", RoleType.ROLE_STUDENT);
        alumni = createUser("Dash Alumni", "dash.alumni@kuet.ac.bd", "1607771", "EEE", RoleType.ROLE_ALUMNI);
    }

    @Test
    @DisplayName("ROLE_ADMIN can load /admin/dashboard with all 16 KPIs, quick actions, and Chart.js containers")
    void adminDashboardLoadsWithKpisQuickActionsAndCharts() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("stats", "totalUsers", "pendingVerifications"))
                .andExpect(content().string(allOf(
                        containsString("Total Users"),
                        containsString("Total Students"),
                        containsString("Total Alumni"),
                        containsString("Total Administrators"),
                        containsString("Active Users"),
                        containsString("Suspended Users"),
                        containsString("Verified Alumni"),
                        containsString("Unverified Alumni"),
                        containsString("Pending Verifications"),
                        containsString("Open Jobs"),
                        containsString("Closed Jobs"),
                        containsString("Job Applications"),
                        containsString("Total Events"),
                        containsString("Event Registrations"),
                        containsString("Published Announcements"),
                        containsString("Published Knowledge Posts")
                )))
                .andExpect(content().string(allOf(
                        containsString("/admin/users"),
                        containsString("/admin/knowledge"),
                        containsString("/admin/verifications"),
                        containsString("/admin/jobs"),
                        containsString("/admin/events")
                )))
                .andExpect(content().string(allOf(
                        containsString("departmentDistributionChart"),
                        containsString("verificationDoughnutChart"),
                        containsString("departmentVerificationStackedChart"),
                        containsString("/js/admin-dashboard.js")
                )));
    }

    @Test
    @DisplayName("Non-admin users and guests cannot access /admin/dashboard")
    void nonAdminCannotAccessDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard")
                        .with(user(new CustomUserDetails(alumni))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard"))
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
}
