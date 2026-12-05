package com.kuet.kuet_connect.integration;

import com.kuet.kuet_connect.dto.AlumniProfileUpdateDto;
import com.kuet.kuet_connect.dto.AlumniRegisterDto;
import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PrivacyLevel;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.AlumniProfileService;
import com.kuet.kuet_connect.service.AlumniVerificationService;
import com.kuet.kuet_connect.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AlumniProfileAndDirectoryTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AlumniProfileService alumniProfileService;

    @Autowired
    private AlumniVerificationService alumniVerificationService;

    @Autowired
    private AlumniProfileRepository alumniProfileRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private User createAlumni(String name, String email, String studentId, String dept, int passYear, String company, boolean verified) {
        AlumniRegisterDto dto = new AlumniRegisterDto();
        dto.setFullName(name);
        dto.setEmail(email);
        dto.setPassword("Secret123");
        dto.setConfirmPassword("Secret123");
        dto.setStudentId(studentId);
        dto.setDepartment(dept);
        dto.setBatch("2k" + (passYear - 4 - 2000));
        dto.setPassingYear(passYear);
        dto.setCurrentCompany(company);
        dto.setCurrentDesignation("Software Engineer");

        User user = userService.registerAlumni(dto);
        if (verified && user.getAlumniProfile() != null) {
            user.getAlumniProfile().setVerified(true);
            alumniProfileRepository.save(user.getAlumniProfile());
        }
        return user;
    }

    @Test
    @DisplayName("1. Alumni profile creation and retrieval by user ID")
    void testAlumniProfileCreationAndRetrieval() {
        User alumni = createAlumni("Hasan Mahmud", "hasan.alumni@kuet.ac.bd", "1407001", "CSE", 2018, "Amazon", false);

        AlumniProfile profile = alumniProfileService.getProfileByUserId(alumni.getId());
        assertNotNull(profile);
        assertEquals("Amazon", profile.getCurrentCompany());
        assertEquals(2018, profile.getPassingYear());
        assertFalse(profile.isVerified());
    }

    @Test
    @DisplayName("2. Alumni profile updating modifies fields and bio")
    void testAlumniProfileUpdating() {
        User alumni = createAlumni("Sultana Razia", "sultana.alumni@kuet.ac.bd", "1407002", "EEE", 2019, "Microsoft", false);

        AlumniProfileUpdateDto updateDto = new AlumniProfileUpdateDto();
        updateDto.setCurrentCompany("Meta");
        updateDto.setCurrentDesignation("Staff Engineer");
        updateDto.setLocation("London, UK");
        updateDto.setBio("KUET EEE graduate passionate about distributed computing.");
        updateDto.setLinkedinUrl("https://linkedin.com/in/sultana-razia");
        updateDto.setPrivacyLevel(PrivacyLevel.MEMBERS_ONLY);

        AlumniProfile updated = alumniProfileService.updateProfile(alumni.getId(), updateDto);

        assertEquals("Meta", updated.getCurrentCompany());
        assertEquals("Staff Engineer", updated.getCurrentDesignation());
        assertEquals("London, UK", updated.getLocation());
        assertEquals(PrivacyLevel.MEMBERS_ONLY, updated.getPrivacyLevel());
    }

    @Test
    @DisplayName("3. Verification workflow: Request submission, Admin approval, and status change")
    void testVerificationWorkflowApproval() {
        User alumni = createAlumni("Kazi Nazrul", "kazi.alumni@kuet.ac.bd", "1307001", "ME", 2017, "Tesla", false);
        User admin = userRepository.findByEmail("admin@kuet.ac.bd").orElseThrow();

        // 1. Submit request
        AlumniVerificationRequest request = alumniVerificationService.submitVerificationRequest(
                alumni.getId(), "1307001", "https://drive.google.com/kuet-degree-cert.pdf"
        );
        assertNotNull(request.getId());
        assertEquals(VerificationStatus.PENDING, request.getStatus());
        assertFalse(alumniProfileService.getProfileByUserId(alumni.getId()).isVerified());

        // 2. Admin approves request
        AlumniVerificationRequest approved = alumniVerificationService.approveRequest(request.getId(), admin.getId());
        assertEquals(VerificationStatus.APPROVED, approved.getStatus());
        assertNotNull(approved.getReviewedAt());
        assertEquals(admin.getId(), approved.getReviewedBy().getId());

        // 3. Profile verified flag is now true
        assertTrue(alumniProfileService.getProfileByUserId(alumni.getId()).isVerified());
    }

    @Test
    @DisplayName("4. Verification workflow: Admin rejection stores reason and keeps profile unverified")
    void testVerificationWorkflowRejection() {
        User alumni = createAlumni("Shakib Al Hasan", "shakib.alumni@kuet.ac.bd", "1207005", "CE", 2016, "BEXIMCO", false);
        User admin = userRepository.findByEmail("admin@kuet.ac.bd").orElseThrow();

        AlumniVerificationRequest request = alumniVerificationService.submitVerificationRequest(
                alumni.getId(), "1207005", "https://invalid-link.com"
        );

        AlumniVerificationRequest rejected = alumniVerificationService.rejectRequest(
                request.getId(), "Uploaded document does not show official university seal.", admin.getId()
        );

        assertEquals(VerificationStatus.REJECTED, rejected.getStatus());
        assertEquals("Uploaded document does not show official university seal.", rejected.getRejectionReason());
        assertFalse(alumniProfileService.getProfileByUserId(alumni.getId()).isVerified());
    }

    @Test
    @WithMockUser(username = "student@kuet.ac.bd", roles = {"STUDENT"})
    @DisplayName("5. Unauthorized verification attempts: Non-admin users are forbidden from approving/rejecting")
    void testUnauthorizedVerificationAction() throws Exception {
        mockMvc.perform(post("/admin/verifications/1/approve"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/verifications/1/reject"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("6. Alumni directory search and multi-criteria filtering")
    void testAlumniSearchAndFiltering() {
        createAlumni("Mushfiqur Rahim", "mushfiq.alumni@kuet.ac.bd", "1107010", "CSE", 2015, "Google", true);
        createAlumni("Tamim Khan", "tamim.khan@kuet.ac.bd", "1107011", "EEE", 2015, "Google", true);
        createAlumni("Mahmudullah Riyad", "riyad.alumni@kuet.ac.bd", "1107012", "CSE", 2014, "Oracle", true);

        Pageable pageable = PageRequest.of(0, 10);

        // Filter by Department "CSE"
        Page<AlumniProfile> cseAlumni = alumniProfileService.searchAlumni(null, "CSE", null, null, true, pageable);
        assertTrue(cseAlumni.getContent().stream().allMatch(p -> p.getUser().getDepartment().equalsIgnoreCase("CSE")));

        // Filter by Passing Year 2015
        Page<AlumniProfile> year2015Alumni = alumniProfileService.searchAlumni(null, null, 2015, null, true, pageable);
        assertTrue(year2015Alumni.getContent().stream().allMatch(p -> p.getPassingYear() == 2015));

        // Filter by Company "Google"
        Page<AlumniProfile> googleAlumni = alumniProfileService.searchAlumni(null, null, null, "Google", true, pageable);
        assertTrue(googleAlumni.getContent().stream().allMatch(p -> p.getCurrentCompany().equalsIgnoreCase("Google")));

        // Search by Name "Mushfiqur"
        Page<AlumniProfile> nameMatch = alumniProfileService.searchAlumni("Mushfiqur", null, null, null, true, pageable);
        assertEquals(1, nameMatch.getTotalElements());
        assertEquals("Mushfiqur Rahim", nameMatch.getContent().get(0).getUser().getFullName());
    }

    @Test
    @DisplayName("7. Alumni directory pagination")
    void testAlumniDirectoryPagination() {
        // Seed multiple verified alumni to test page slicing
        for (int i = 1; i <= 7; i++) {
            createAlumni("Alumni Test " + i, "batch.alumni." + i + "@kuet.ac.bd", "100700" + i, "CSE", 2015, "TechCorp", true);
        }

        // Request page 0 with size 3
        Pageable page0 = PageRequest.of(0, 3);
        Page<AlumniProfile> firstPage = alumniProfileService.searchAlumni(null, null, null, "TechCorp", true, page0);
        assertEquals(3, firstPage.getNumberOfElements());
        assertEquals(0, firstPage.getNumber());
        assertTrue(firstPage.hasNext());

        // Request page 1 with size 3
        Pageable page1 = PageRequest.of(1, 3);
        Page<AlumniProfile> secondPage = alumniProfileService.searchAlumni(null, null, null, "TechCorp", true, page1);
        assertEquals(3, secondPage.getNumberOfElements());
        assertEquals(1, secondPage.getNumber());

        // Request page 2 with size 3
        Pageable page2 = PageRequest.of(2, 3);
        Page<AlumniProfile> thirdPage = alumniProfileService.searchAlumni(null, null, null, "TechCorp", true, page2);
        assertEquals(1, thirdPage.getNumberOfElements());
        assertFalse(thirdPage.hasNext());
    }

    @Test
    @DisplayName("8. REST API: GET /api/alumni returns paginated JSON results")
    void testAlumniRestApi() throws Exception {
        createAlumni("Rest Alumni", "rest.alumni@kuet.ac.bd", "1907099", "CSE", 2023, "Apple", true);

        mockMvc.perform(get("/api/alumni?company=Apple")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].currentCompany").value("Apple"))
                .andExpect(jsonPath("$.content[0].verified").value(true));

        mockMvc.perform(get("/api/alumni/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
