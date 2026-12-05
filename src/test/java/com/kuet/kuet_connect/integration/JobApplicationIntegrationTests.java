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
class JobApplicationIntegrationTests {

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

        jobOwner = createAlumni("App Job Owner", "app.owner@kuet.ac.bd", "1507011", true);
        otherAlumni = createAlumni("App Other Alumni", "app.other@kuet.ac.bd", "1507012", true);
        studentOne = createStudent("Student One", "app.student1@kuet.ac.bd", "2107011");
        studentTwo = createStudent("Student Two", "app.student2@kuet.ac.bd", "2107012");
        admin = createAdmin("App Admin", "app.admin@kuet.ac.bd");

        openJob = new Job();
        openJob.setTitle("Software Engineer Intern");
        openJob.setDescription("Spring Boot & PostgreSQL internship");
        openJob.setCompanyName("KUET Tech");
        openJob.setLocation("Dhaka");
        openJob.setEmploymentType(EmploymentType.INTERNSHIP);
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
        dto.setCurrentCompany("Tech Ltd");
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
                "resume", "resume.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes());
    }

    @Test
    @DisplayName("1. Student submits application and duplicate application is rejected with 409 Conflict")
    void studentSubmitsAndDuplicateRejected() throws Exception {
        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Excited to join KUET Tech!")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.resumeFileName").value("resume.pdf"));

        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Trying to apply again")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("2. Student can view own applications and cannot see another student's applications")
    void studentApplicationHistoryIsolation() throws Exception {
        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Student One cover letter")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/my")
                        .with(user(new CustomUserDetails(studentOne))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].jobTitle").value("Software Engineer Intern"));

        mockMvc.perform(get("/api/applications/my")
                        .with(user(new CustomUserDetails(studentTwo))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("3. Job owner and Admin can view/manage applications; other alumni is forbidden")
    void ownerAndAdminManageApplicationsOtherAlumniForbidden() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Student One application")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Long appId = Long.valueOf(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/jobs/" + openJob.getId() + "/applications")
                        .with(user(new CustomUserDetails(jobOwner))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/jobs/" + openJob.getId() + "/applications")
                        .with(user(new CustomUserDetails(otherAlumni))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
    }

    @Test
    @DisplayName("4. Resume download authorized for applicant, job owner, and admin; forbidden for others")
    void resumeDownloadAuthorization() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Resume auth test")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = Long.valueOf(result.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(studentOne))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(jobOwner))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(studentTwo))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/applications/" + appId + "/resume")
                        .with(user(new CustomUserDetails(otherAlumni))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("5. Job with applications cannot be deleted but can be closed")
    void jobWithApplicationsCannotBeDeleted() throws Exception {
        mockMvc.perform(multipart("/api/jobs/" + openJob.getId() + "/applications")
                        .file(validPdf())
                        .param("coverLetter", "Prevent deletion")
                        .with(user(new CustomUserDetails(studentOne)))
                        .with(csrf()))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(user(new CustomUserDetails(jobOwner)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }
}

