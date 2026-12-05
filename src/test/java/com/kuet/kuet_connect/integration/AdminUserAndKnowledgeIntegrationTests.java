package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.entity.KnowledgePost;
import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.repository.KnowledgePostRepository;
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

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AdminUserAndKnowledgeIntegrationTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private KnowledgePostRepository knowledgePostRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User admin;
    private User secondAdmin;
    private User student;
    private User alumni;
    private KnowledgePost draftPost;
    private KnowledgePost publishedPost;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        admin = createUser("Mod Admin", "mod.admin@kuet.ac.bd", null, "CSE", RoleType.ROLE_ADMIN, UserStatus.ACTIVE);
        secondAdmin = createUser("Second Admin", "mod.admin2@kuet.ac.bd", null, "EEE", RoleType.ROLE_ADMIN, UserStatus.ACTIVE);
        student = createUser("Searchable Student", "mod.student@kuet.ac.bd", "2107881", "CSE", RoleType.ROLE_STUDENT, UserStatus.ACTIVE);
        alumni = createUser("Suspended Alumni", "mod.alumni@kuet.ac.bd", "1607881", "ME", RoleType.ROLE_ALUMNI, UserStatus.SUSPENDED);

        draftPost = new KnowledgePost();
        draftPost.setTitle("Draft Career Guide");
        draftPost.setSummary("Summary of draft guide");
        draftPost.setContent("Detailed draft content for KUET students.");
        draftPost.setCategory(PostCategory.CAREER_ADVICE);
        draftPost.setStatus(PostStatus.DRAFT);
        draftPost.setAuthor(alumni);
        draftPost = knowledgePostRepository.save(draftPost);

        publishedPost = new KnowledgePost();
        publishedPost.setTitle("Published Interview Prep");
        publishedPost.setSummary("Summary of interview prep");
        publishedPost.setContent("Detailed interview prep content.");
        publishedPost.setCategory(PostCategory.INTERVIEW_PREP);
        publishedPost.setStatus(PostStatus.PUBLISHED);
        publishedPost.setPublishedAt(LocalDateTime.now());
        publishedPost.setAuthor(alumni);
        publishedPost = knowledgePostRepository.save(publishedPost);
    }

    @Test
    @DisplayName("Admin can list, search, paginate, and filter users by role and status")
    void adminUserListingSearchAndFilters() throws Exception {
        mockMvc.perform(get("/admin/users")
                        .param("page", "0")
                        .param("size", "5")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"))
                .andExpect(model().attributeExists("users", "totalUsers", "activeUsers", "suspendedUsers"));

        // Search by student ID
        mockMvc.perform(get("/admin/users")
                        .param("keyword", "2107881")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Searchable Student")))
                .andExpect(content().string(not(containsString("Suspended Alumni"))));

        // Filter by role & status
        mockMvc.perform(get("/admin/users")
                        .param("role", "ROLE_ALUMNI")
                        .param("status", "SUSPENDED")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Suspended Alumni")))
                .andExpect(content().string(not(containsString("Searchable Student"))));

        // View user details
        mockMvc.perform(get("/admin/users/" + student.getId())
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/user-detail"))
                .andExpect(content().string(containsString("mod.student@kuet.ac.bd")));
    }

    @Test
    @DisplayName("Admin can toggle user enabled, suspend/activate user, and self-lockout is blocked")
    void adminUserStateChangesAndSelfProtection() throws Exception {
        mockMvc.perform(post("/admin/users/" + student.getId() + "/toggle-enabled")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));

        assertFalse(userRepository.findById(student.getId()).orElseThrow().isEnabled());

        mockMvc.perform(post("/admin/users/" + student.getId() + "/status")
                        .param("status", "SUSPENDED")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        assertEquals(UserStatus.SUSPENDED, userRepository.findById(student.getId()).orElseThrow().getStatus());

        // Self-disable blocked with errorMessage flash
        mockMvc.perform(post("/admin/users/" + admin.getId() + "/toggle-enabled")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        assertTrue(userRepository.findById(admin.getId()).orElseThrow().isEnabled());

        // Self-demotion blocked with errorMessage flash
        mockMvc.perform(post("/admin/users/" + admin.getId() + "/toggle-admin")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        // Demoting secondAdmin works while primary admin remains
        mockMvc.perform(post("/admin/users/" + secondAdmin.getId() + "/toggle-admin")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("Admin can list, filter, publish, unpublish, and delete knowledge posts")
    void adminKnowledgeModerationWorkflow() throws Exception {
        mockMvc.perform(get("/admin/knowledge")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/knowledge"))
                .andExpect(content().string(containsString("Draft Career Guide")))
                .andExpect(content().string(containsString("Published Interview Prep")));

        // Filter by category & status
        mockMvc.perform(get("/admin/knowledge")
                        .param("category", "CAREER_ADVICE")
                        .param("status", "DRAFT")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Draft Career Guide")))
                .andExpect(content().string(not(containsString("Published Interview Prep"))));

        // Publish draft
        mockMvc.perform(post("/admin/knowledge/" + draftPost.getId() + "/publish")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/knowledge"))
                .andExpect(flash().attributeExists("successMessage"));

        assertEquals(PostStatus.PUBLISHED, knowledgePostRepository.findById(draftPost.getId()).orElseThrow().getStatus());

        // Unpublish published post
        mockMvc.perform(post("/admin/knowledge/" + publishedPost.getId() + "/unpublish")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        assertEquals(PostStatus.DRAFT, knowledgePostRepository.findById(publishedPost.getId()).orElseThrow().getStatus());

        // Delete post
        mockMvc.perform(post("/admin/knowledge/" + draftPost.getId() + "/delete")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        assertTrue(knowledgePostRepository.findById(draftPost.getId()).isEmpty());
    }

    @Test
    @DisplayName("Non-admin users and guests cannot access /admin/users or /admin/knowledge")
    void unauthorizedUsersBlockedFromAdminUserAndKnowledgeEndpoints() throws Exception {
        mockMvc.perform(get("/admin/users").with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/knowledge").with(user(new CustomUserDetails(alumni))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/knowledge/" + draftPost.getId() + "/publish")
                        .with(user(new CustomUserDetails(student)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin/knowledge"))
                .andExpect(status().is3xxRedirection());
    }

    private User createUser(String name, String email, String studentId, String department, RoleType roleType, UserStatus status) {
        Role role = roleRepository.findByName(roleType)
                .orElseGet(() -> roleRepository.save(new Role(roleType)));

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setStudentId(studentId);
        user.setDepartment(department);
        user.setStatus(status);
        user.setEnabled(true);
        user.addRole(role);
        return userRepository.save(user);
    }
}
