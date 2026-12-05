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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class JobManagementIntegrationTests {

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

    private User verifiedAlumni;
    private User otherVerifiedAlumni;
    private User unverifiedAlumni;
    private User student;
    private User admin;
    private Job openJob;
    private Job closedJob;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        verifiedAlumni = createAlumni("Verified Owner", "job.owner@kuet.ac.bd", "1507001", true);
        otherVerifiedAlumni = createAlumni("Other Alumni", "job.other@kuet.ac.bd", "1507002", true);
        unverifiedAlumni = createAlumni("Unverified Alumni", "job.unverified@kuet.ac.bd", "1507003", false);
        student = createStudent("Student User", "job.student@kuet.ac.bd", "2107001");
        admin = createAdmin("Job Admin", "job.admin@kuet.ac.bd");

        openJob = createJob("Senior Java Developer", "Spring Boot microservices", "Brain Station", "Dhaka",
                EmploymentType.FULL_TIME, JobStatus.OPEN, LocalDate.now().plusDays(20), verifiedAlumni);

        closedJob = createJob("Frontend Intern", "React & Bootstrap", "Enosis", "Remote",
                EmploymentType.INTERNSHIP, JobStatus.CLOSED, LocalDate.now().plusDays(10), verifiedAlumni);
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

    private Job createJob(String title, String desc, String company, String location,
                          EmploymentType type, JobStatus status, LocalDate deadline, User owner) {
        Job job = new Job();
        job.setTitle(title);
        job.setDescription(desc);
        job.setCompanyName(company);
        job.setLocation(location);
        job.setEmploymentType(type);
        job.setStatus(status);
        job.setApplicationDeadline(deadline);
        job.setPostedBy(owner);
        return jobRepository.save(job);
    }

    @Test
    @DisplayName("1. Guest can browse public job listings and view job details")
    void guestCanBrowsePublicJobs() throws Exception {
        mockMvc.perform(get("/jobs"))
                .andExpect(status().isOk())
                .andExpect(view().name("jobs/list"))
                .andExpect(content().string(containsString("Senior Java Developer")));

        mockMvc.perform(get("/jobs/" + openJob.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("jobs/detail"))
                .andExpect(content().string(containsString("Brain Station")));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", hasItem("Senior Java Developer")))
                .andExpect(jsonPath("$.content[*].title", not(hasItem("Frontend Intern"))));

        mockMvc.perform(get("/api/jobs/" + openJob.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Senior Java Developer"));
    }

    @Test
    @DisplayName("2. Guest cannot access protected job creation routes")
    void guestCannotCreateJob() throws Exception {
        mockMvc.perform(get("/jobs/new"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/api/jobs")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Test\"}"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("3. Student and unverified alumni cannot create jobs; verified alumni can")
    void roleAndVerificationEnforcementOnCreate() throws Exception {
        String payload = """
                {
                  "title": "Cloud Engineer",
                  "description": "AWS & Kubernetes",
                  "companyName": "CloudCo",
                  "location": "Dhaka",
                  "employmentType": "FULL_TIME",
                  "salaryInfo": "80,000 BDT",
                  "applicationDeadline": "%s"
                }
                """.formatted(LocalDate.now().plusDays(15));

        mockMvc.perform(post("/api/jobs")
                        .with(user(new CustomUserDetails(student)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/jobs")
                        .with(user(new CustomUserDetails(unverifiedAlumni)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/jobs")
                        .with(user(new CustomUserDetails(verifiedAlumni)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Cloud Engineer"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    @DisplayName("4. Non-owner alumni cannot edit or delete another alumni's job")
    void nonOwnerCannotEditOrDelete() throws Exception {
        String updatePayload = """
                {
                  "title": "Hacked Title",
                  "description": "Updated",
                  "companyName": "Brain Station",
                  "location": "Dhaka",
                  "employmentType": "FULL_TIME",
                  "applicationDeadline": "%s"
                }
                """.formatted(LocalDate.now().plusDays(20));

        mockMvc.perform(put("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(otherVerifiedAlumni)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(otherVerifiedAlumni)))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("5. Admin can view admin jobs page, close, and delete any job")
    void adminCanManageJobs() throws Exception {
        mockMvc.perform(get("/admin/jobs")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/jobs"))
                .andExpect(content().string(containsString("Senior Java Developer")));

        mockMvc.perform(patch("/api/jobs/" + openJob.getId() + "/close")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(delete("/api/jobs/" + openJob.getId())
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("6. Strategy Pattern search, multi-filter, closed filter, and pagination return accurate results")
    void searchFilteringAndPagination() throws Exception {
        mockMvc.perform(get("/api/jobs")
                        .param("keyword", "java")
                        .param("location", "dhaka")
                        .param("employmentType", "FULL_TIME")
                        .param("company", "brain")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].title").value("Senior Java Developer"));

        mockMvc.perform(get("/api/jobs")
                        .param("status", "CLOSED")
                        .param("activeOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", hasItem("Frontend Intern")));
    }
}

