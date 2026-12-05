package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.dto.AlumniRegisterDto;
import com.kuet.kuet_connect.dto.StudentRegisterDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.Role;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.RoleRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.CustomUserDetails;
import com.kuet.kuet_connect.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class JobSecurityAndAdminAuthorizationTests {

    @TempDir
    static Path tempResumeDir;

    @DynamicPropertySource
    static void registerTempUploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.upload.resume-dir", () -> tempResumeDir.toAbsolutePath().toString());
    }

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AlumniProfileRepository alumniProfileRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User jobOwner;
    private User otherAlumni;
    private User studentOne;
    private User studentTwo;
    private User admin;
    private Job openJob;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        jobOwner = createAlumni("Sec Owner", "sec.owner@kuet.ac.bd", "1507021", true);
        otherAlumni = createAlumni("Sec Other", "sec.other@kuet.ac.bd", "1507022", true);
        studentOne = createStudent("Sec Student 1", "sec.student1@kuet.ac.bd", "2107021");
        studentTwo = createStudent("Sec Student 2", "sec.student2@kuet.ac.bd", "2107022");
        admin = createAdmin("Sec Admin", "sec.admin@kuet.ac.bd");

        openJob = new Job();
        openJob.setTitle("Security Test Role");
        openJob.setDescription("Backend security engineering");
        openJob.setCompanyName("SecureTech");
        openJob.setLocation("Dhaka");
        openJob.setEmploymentType(EmploymentType.FULL_TIME);
        openJob.setStatus(JobStatus.OPEN);
        openJob.setApplicationDeadline(LocalDate.now().plusDays(15));
        openJob.setPostedBy(jobOwner);
        openJob = jobRepository.save(openJob);
    }

    private User createAlumni(String name, String email, String studentId, boolean verified) {
        AlumniRegisterDto dto = new AlumniRegisterDto();
        dto.setFullName(name);
        dto.setEmail(email);
        dto.setPassword("Secret123");
        dto.setConfirmPassword("Secret123");
        dto.setStudentId(studentId);
        dto.setDepartment("CSE");
        dto.setBatch("2k15");
        dto.setPassingYear(2020);
        dto.setCurrentCompany("SecureTech");
        dto.setCurrentDesignation("Engineer");
        User u = userService.registerAlumni(dto);
        if (verified && u.getAlumniProfile() != null) {
            u.getAlumniProfile().setVerified(true);
            alumniProfileRepository.save(u.getAlumniProfile());
        }
        return u;
    }

    private User createStudent(String name, String email, String studentId) {
        StudentRegisterDto dto = new StudentRegisterDto();
        dto.setFullName(name);
        dto.setEmail(email);
        dto.setPassword("Secret123");
        dto.setConfirmPassword("Secret123");
        dto.setStudentId(studentId);
        dto.setDepartment("CSE");
        return userService.registerStudent(dto);
    }

    private User createAdmin(String name, String email) {
        Role adminRole = roleRepository.findByName(RoleType.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleType.ROLE_ADMIN)));
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("Admin123"));
        u.setDepartment("CSE");
        u.setStatus(UserStatus.ACTIVE);
        u.setEnabled(true);
        u.addRole(adminRole);
        return userRepository.save(u);
    }

    private MockMultipartFile validPdf() {
        return new MockMultipartFile(
                "resume", "cv.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes());
    }

    private Long submitApplicationAs(User student, Job job) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/jobs/" + job.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Applying for security test role.")
                        .with(user(new CustomUserDetails(student)))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();
        return Long.valueOf(result.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    @DisplayName("1. Guest cannot edit, close, or delete jobs; Admin cannot create jobs")
    void guestAndAdminJobEndpointBoundaries() throws Exception {
        String jobPayload = """
                {
                  "title": "New Role",
                  "description": "Desc",
                  "companyName": "Co",
                  "location": "Dhaka",
                  "employmentType": "FULL_TIME",
                  "applicationDeadline": "%s"
                }
                """.formatted(LocalDate.now().plusDays(10));

        // Guest cannot edit, close, or delete
        mockMvc.perform(get("/jobs/" + openJob.getId() + "/edit"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(put("/api/jobs/" + openJob.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(delete("/api/jobs/" + openJob.getId())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // Admin cannot create jobs (only verified alumni can)
        mockMvc.perform(post("/api/jobs")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("2. Non-owner alumni cannot close job; owner can edit, close, and delete job without applications")
    void ownerVsNonOwnerJobLifecycle() throws Exception {
        // Non-owner cannot close
        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(user(new CustomUserDetails(otherAlumni)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // Owner can edit, close, and delete when no applications exist
        String updatePayload = """
                {
                  "title": "Updated Security Role",
                  "description": "Updated desc",
                  "companyName": "SecureTech",
                  "location": "Dhaka",
                  "employmentType": "FULL_TIME",
                  "applicationDeadline": "%s"
                }
                """.formatted(LocalDate.now().plusDays(20));

        mockMvc.perform(put("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Security Role"));

        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(delete("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("3. Non-students (alumni, admin, guest) cannot submit applications")
    void nonStudentCannotSubmitApplication() throws Exception {
        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Alumni trying to apply")
                        .with(user(new CustomUserDetails(otherAlumni)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Admin trying to apply")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Guest trying to apply")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("4. Unrelated users cannot update application status; invalid transition returns 400 Bad Request")
    void applicationStatusAuthorizationAndInvalidTransitionApi() throws Exception {
        Long appId = submitApplicationAs(studentOne, openJob);

        // Student cannot update own application status
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isForbidden());

        // Non-owner alumni cannot update application status
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .with(user(new CustomUserDetails(otherAlumni)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVIEWED\"}"))
                .andExpect(status().isForbidden());

        // Owner transitions PENDING -> ACCEPTED (terminal)
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // Admin attempting invalid terminal transition ACCEPTED -> PENDING returns 400 Bad Request
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Invalid status transition")));
    }

    @Test
    @DisplayName("5. Admin can view applications & download resume; unauthorized responses never expose storage paths")
    void adminResumeAccessAndPathNonExposure() throws Exception {
        Long appId = submitApplicationAs(studentOne, openJob);

        // Admin can view applications list
        mockMvc.perform(get("/api/jobs/" + openJob.getId() + "/applications")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        // Admin can download resume
        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // Unauthorized student gets 403 without exposing physical storage paths
        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(studentTwo))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", not(containsString(tempResumeDir.toString()))))
                .andExpect(jsonPath("$.message", not(containsString(".pdf"))));

        // Guest cannot download resume
        mockMvc.perform(get("/api/applications/" + appId + "/resume"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("6. Closing a job preserves application history intact")
    void closingJobPreservesApplications() throws Exception {
        submitApplicationAs(studentOne, openJob);

        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(get("/api/jobs/" + openJob.getId() + "/applications")
                        .with(user(new CustomUserDetails(jobOwner))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/applications/my")
                        .with(user(new CustomUserDetails(studentOne))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].jobStatus").value("CLOSED"));
    }
}

