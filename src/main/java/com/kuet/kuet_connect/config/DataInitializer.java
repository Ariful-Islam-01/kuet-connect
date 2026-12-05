package com.kuet.kuet_connect.config;

import com.kuet.kuet_connect.entity.*;
import com.kuet.kuet_connect.entity.enums.*;
import com.kuet.kuet_connect.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AlumniVerificationRequestRepository verificationRequestRepository;
    private final JobRepository jobRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final KnowledgePostRepository knowledgePostRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           AlumniVerificationRequestRepository verificationRequestRepository,
                           JobRepository jobRepository,
                           EventRepository eventRepository,
                           EventRegistrationRepository eventRegistrationRepository,
                           KnowledgePostRepository knowledgePostRepository,
                           AnnouncementRepository announcementRepository,
                           NotificationRepository notificationRepository,
                           PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.verificationRequestRepository = verificationRequestRepository;
        this.jobRepository = jobRepository;
        this.eventRepository = eventRepository;
        this.eventRegistrationRepository = eventRegistrationRepository;
        this.knowledgePostRepository = knowledgePostRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role studentRole = roleRepository.findByName(RoleType.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleType.ROLE_STUDENT)));
        Role alumniRole = roleRepository.findByName(RoleType.ROLE_ALUMNI)
                .orElseGet(() -> roleRepository.save(new Role(RoleType.ROLE_ALUMNI)));
        Role adminRole = roleRepository.findByName(RoleType.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleType.ROLE_ADMIN)));

        // 1. Admins (2)
        User primaryAdmin = ensureAdmin("KUET System Admin", "admin@kuet.ac.bd", "admin123", "CSE", adminRole);
        ensureAdmin("Dr. Mahbubur Rahman", "registrar.admin@kuet.ac.bd", "admin123", "ECE", adminRole);

        // 2. Alumni & KUET Faculty (14 total: 12 verified including 6 KUET faculty + 2 pending verification)
        List<User> verifiedAlumni = seedAlumniAndFaculty(alumniRole);

        // 3. Students (30)
        List<User> students = seedStudents(studentRole);

        // 4. Jobs (8)
        seedJobsIfEmpty(verifiedAlumni);

        // 5. Events (6) & Registrations
        List<Event> events = seedEventsIfEmpty(verifiedAlumni, primaryAdmin);
        seedEventRegistrationsIfEmpty(events, students);

        // 6. Knowledge Hub (6)
        seedKnowledgePostsIfEmpty(verifiedAlumni, primaryAdmin);

        // 7. Announcements (4)
        seedAnnouncementsIfEmpty(primaryAdmin);

        // 8. Notifications
        seedNotificationsIfEmpty(verifiedAlumni, students, events);
    }

    private User ensureAdmin(String fullName, String email, String rawPassword, String department, Role adminRole) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User admin = new User();
            admin.setFullName(fullName);
            admin.setEmail(email);
            admin.setPassword(passwordEncoder.encode(rawPassword));
            admin.setDepartment(department);
            admin.setStatus(UserStatus.ACTIVE);
            admin.setEnabled(true);
            admin.addRole(adminRole);
            return userRepository.save(admin);
        });
    }

    private User ensureAlumni(String fullName, String email, String rawPassword, String studentId, String dept,
                              String batch, int passingYear, String degree, String designation, String company,
                              String industry, String location, String bio, boolean verified, Role alumniRole) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setFullName(fullName);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setStudentId(studentId);
            user.setDepartment(dept);
            user.setStatus(UserStatus.ACTIVE);
            user.setEnabled(true);
            user.addRole(alumniRole);

            AlumniProfile profile = new AlumniProfile();
            profile.setUser(user);
            profile.setBatch(batch);
            profile.setPassingYear(passingYear);
            profile.setDegree(degree);
            profile.setCurrentDesignation(designation);
            profile.setCurrentCompany(company);
            profile.setIndustry(industry);
            profile.setLocation(location);
            profile.setBio(bio);
            profile.setLinkedinUrl("https://linkedin.com");
            profile.setGithubUrl("https://github.com");
            profile.setPrivacyLevel(PrivacyLevel.PUBLIC);
            profile.setVerified(verified);

            user.setAlumniProfile(profile);
            User saved = userRepository.save(user);

            if (!verified) {
                AlumniVerificationRequest req = new AlumniVerificationRequest();
                req.setUser(saved);
                req.setStudentId(studentId);
                req.setDocumentUrl("https://kuet.ac.bd/verification/" + studentId + ".pdf");
                req.setStatus(VerificationStatus.PENDING);
                verificationRequestRepository.save(req);
            }
            return saved;
        });
    }

    private User ensureStudent(String fullName, String email, String studentId, String dept, Role studentRole) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User student = new User();
            student.setFullName(fullName);
            student.setEmail(email);
            student.setPassword(passwordEncoder.encode("student123"));
            student.setStudentId(studentId);
            student.setDepartment(dept);
            student.setStatus(UserStatus.ACTIVE);
            student.setEnabled(true);
            student.addRole(studentRole);
            return userRepository.save(student);
        });
    }

    private List<User> seedAlumniAndFaculty(Role alumniRole) {
        List<User> verified = new ArrayList<>();

        // Sample Verified Alumni (preserved)
        verified.add(ensureAlumni("Tanvir Ahmed", "alumni.sample@kuet.ac.bd", "alumni123", "1607001", "CSE",
                "2k16", 2021, "B.Sc. in Computer Science and Engineering", "Senior Software Engineer", "Google",
                "Technology", "Singapore", "Proud KUETian passionate about distributed systems and cloud architecture.", true, alumniRole));

        // 6 KUET Faculty Members (Verified Alumni)
        verified.add(ensureAlumni("Dr. KaziMd. Rokibul Alam", "rokibul.cse@kuet.ac.bd", "alumni123", "0107005", "CSE",
                "2k01", 2005, "Ph.D. in Computer Science", "Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Faculty in CSE specializing in data security, cryptography, and distributed computing.", true, alumniRole));
        verified.add(ensureAlumni("Dr. Md. Rafiqul Islam", "rafiqul.ece@kuet.ac.bd", "alumni123", "0209012", "ECE",
                "2k02", 2006, "Ph.D. in Electronics and Communication Engineering", "Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Researching smart grids, embedded systems, and wireless communication.", true, alumniRole));
        verified.add(ensureAlumni("Dr. Mohammad Ariful Islam", "ariful.me@kuet.ac.bd", "alumni123", "0405009", "ME",
                "2k04", 2008, "Ph.D. in Mechanical Engineering", "Associate Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Focusing on thermal engineering, CFD modeling, and sustainable manufacturing.", true, alumniRole));
        verified.add(ensureAlumni("Dr. S. M. Moniruzzaman", "monir.ce@kuet.ac.bd", "alumni123", "0501014", "CE",
                "2k05", 2009, "Ph.D. in Civil Engineering", "Associate Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Structural engineering researcher working on resilient infrastructure in coastal Bangladesh.", true, alumniRole));
        verified.add(ensureAlumni("Farhana Yasmin", "farhana.ece@kuet.ac.bd", "alumni123", "1309018", "ECE",
                "2k13", 2018, "M.Sc. in Electronics and Communication Engineering", "Assistant Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Teaching VLSI design, embedded systems, and wireless communication.", true, alumniRole));
        verified.add(ensureAlumni("Tariqul Islam", "tariqul.ipe@kuet.ac.bd", "alumni123", "1411007", "IPE",
                "2k14", 2019, "M.Sc. in Industrial Engineering", "Assistant Professor", "Khulna University of Engineering & Technology (KUET)",
                "Higher Education & Research", "Khulna, Bangladesh", "Specializing in supply chain optimization, lean manufacturing, and operations research.", true, alumniRole));

        // 5 Bangladeshi & Global Industry Alumni (Verified)
        verified.add(ensureAlumni("Sabbir Hossain", "sabbir.bs23@kuet.ac.bd", "alumni123", "1707022", "CSE",
                "2k17", 2022, "B.Sc. in Computer Science and Engineering", "Software Architect", "Brain Station 23",
                "Software & IT", "Dhaka, Bangladesh", "Building enterprise Java & Spring Boot fintech platforms in Dhaka.", true, alumniRole));
        verified.add(ensureAlumni("Nusrat Jahan Mim", "nusrat.bkash@kuet.ac.bd", "alumni123", "1807031", "CSE",
                "2k18", 2023, "B.Sc. in Computer Science and Engineering", "Backend Software Engineer", "bKash Limited",
                "FinTech", "Dhaka, Bangladesh", "Working on high-throughput payment microservices and API reliability.", true, alumniRole));
        verified.add(ensureAlumni("Mehedi Hasan", "mehedi.enosis@kuet.ac.bd", "alumni123", "1609015", "ECE",
                "2k16", 2021, "B.Sc. in Electronics and Communication Engineering", "Senior QA & Automation Lead", "Enosis Solutions",
                "Software & IT", "Dhaka, Bangladesh", "Passionate about test automation, CI/CD, and mentoring fresh KUET graduates.", true, alumniRole));
        verified.add(ensureAlumni("Rakibul Hasan", "rakibul.samsung@kuet.ac.bd", "alumni123", "1709044", "ECE",
                "2k17", 2022, "B.Sc. in Electronics and Communication Engineering", "Senior R&D Engineer", "Samsung R&D Institute Bangladesh",
                "Consumer Electronics & AI", "Dhaka, Bangladesh", "Developing embedded AI and Android framework solutions.", true, alumniRole));
        verified.add(ensureAlumni("Tasnim Tabassum", "tasnim.therap@kuet.ac.bd", "alumni123", "1807019", "CSE",
                "2k18", 2023, "B.Sc. in Computer Science and Engineering", "Software Engineer", "Therap (BD) Ltd.",
                "Healthcare IT", "Dhaka, Bangladesh", "Java & PostgreSQL developer crafting accessible healthcare applications.", true, alumniRole));

        // 2 Unverified Alumni with Pending Verification Requests (for Admin review testing)
        ensureAlumni("Ashraful Alam", "ashraful.gp@kuet.ac.bd", "alumni123", "1909025", "ECE",
                "2k19", 2024, "B.Sc. in Electronics and Communication Engineering", "Network Engineer", "Grameenphone Ltd.",
                "Telecommunications", "Dhaka, Bangladesh", "Telecom core network engineer.", false, alumniRole);
        ensureAlumni("Kamrul Hasan", "kamrul.walton@kuet.ac.bd", "alumni123", "1905011", "ME",
                "2k19", 2024, "B.Sc. in Mechanical Engineering", "Assistant Engineer", "Walton Hi-Tech Industries PLC",
                "Manufacturing", "Gazipur, Bangladesh", "Product design and HVAC manufacturing engineer.", false, alumniRole);

        return verified;
    }

    private List<User> seedStudents(Role studentRole) {
        String[][] records = {
                {"Sadman Sakib", "sadman.2007002@stud.kuet.ac.bd", "2007002", "CSE"},
                {"Nafisa Anjum", "nafisa.2007012@stud.kuet.ac.bd", "2007012", "CSE"},
                {"Tahmidul Islam", "tahmid.2007025@stud.kuet.ac.bd", "2007025", "CSE"},
                {"Fariha Rahman", "fariha.2003004@stud.kuet.ac.bd", "2003004", "EEE"},
                {"Mahmudul Hasan", "mahmud.2003019@stud.kuet.ac.bd", "2003019", "EEE"},
                {"Sadia Afrin", "sadia.2005008@stud.kuet.ac.bd", "2005008", "ME"},
                {"Rashedul Karim", "rashed.2005033@stud.kuet.ac.bd", "2005033", "ME"},
                {"Lamia Akter", "lamia.2001015@stud.kuet.ac.bd", "2001015", "CE"},
                {"Imran Hossain", "imran.2001042@stud.kuet.ac.bd", "2001042", "CE"},
                {"Tanjila Sultana", "tanjila.2009011@stud.kuet.ac.bd", "2009011", "ECE"},
                {"Zayed Bin Tariq", "zayed.2107003@stud.kuet.ac.bd", "2107003", "CSE"},
                {"Maliha Chowdhury", "maliha.2107018@stud.kuet.ac.bd", "2107018", "CSE"},
                {"Shafiqul Islam", "shafiq.2107045@stud.kuet.ac.bd", "2107045", "CSE"},
                {"Nadia Islam", "nadia.2103009@stud.kuet.ac.bd", "2103009", "EEE"},
                {"Sakib Al Hasan", "sakib.2103027@stud.kuet.ac.bd", "2103027", "EEE"},
                {"Jannatul Ferdous", "jannat.2105014@stud.kuet.ac.bd", "2105014", "ME"},
                {"Arman Ullah", "arman.2101022@stud.kuet.ac.bd", "2101022", "CE"},
                {"Sumaiya Khatun", "sumaiya.2109006@stud.kuet.ac.bd", "2109006", "ECE"},
                {"Farhan Sadik", "farhan.2111012@stud.kuet.ac.bd", "2111012", "IPE"},
                {"Tasnia Tarannum", "tasnia.2115005@stud.kuet.ac.bd", "2115005", "BME"},
                {"Raihan Kabir", "raihan.2207007@stud.kuet.ac.bd", "2207007", "CSE"},
                {"Mushfiqur Rahman", "mushfiq.2207029@stud.kuet.ac.bd", "2207029", "CSE"},
                {"Anika Tabassum", "anika.2203016@stud.kuet.ac.bd", "2203016", "EEE"},
                {"Naimur Rahman", "naimur.2205021@stud.kuet.ac.bd", "2205021", "ME"},
                {"Proma Das", "proma.2201009@stud.kuet.ac.bd", "2201009", "CE"},
                {"Hasibul Alam", "hasib.2213010@stud.kuet.ac.bd", "2213010", "MSE"},
                {"Tasfia Haque", "tasfia.2217004@stud.kuet.ac.bd", "2217004", "TE"},
                {"Adnan Sami", "adnan.2219013@stud.kuet.ac.bd", "2219013", "URP"},
                {"Rubaiya Khan", "rubaiya.2307011@stud.kuet.ac.bd", "2307011", "CSE"},
                {"Sajidul Haque", "sajid.2303024@stud.kuet.ac.bd", "2303024", "EEE"}
        };

        List<User> students = new ArrayList<>();
        for (String[] r : records) {
            students.add(ensureStudent(r[0], r[1], r[2], r[3], studentRole));
        }
        return students;
    }

    private void seedJobsIfEmpty(List<User> verifiedAlumni) {
        if (verifiedAlumni.size() < 12) {
            return;
        }
        Set<String> existingTitles = jobRepository.findAll().stream()
                .map(Job::getTitle)
                .collect(Collectors.toCollection(HashSet::new));
        LocalDate today = LocalDate.now();
        saveJobIfMissing(existingTitles, "Junior Java & Spring Boot Developer",
                "Develop and maintain RESTful microservices using Java 21, Spring Boot, and PostgreSQL. Ideal for fresh KUET CSE/ECE graduates.",
                "Brain Station 23", "Dhaka, Bangladesh", EmploymentType.FULL_TIME, "55,000 - 70,000 BDT/month",
                today.plusDays(30), JobStatus.OPEN, verifiedAlumni.get(7));
        saveJobIfMissing(existingTitles, "Backend Software Engineering Intern",
                "6-month paid internship working on high-scale payment APIs, unit testing, and cloud deployment.",
                "bKash Limited", "Dhaka, Bangladesh", EmploymentType.INTERNSHIP, "25,000 BDT/month",
                today.plusDays(25), JobStatus.OPEN, verifiedAlumni.get(8));
        saveJobIfMissing(existingTitles, "QA Automation & SDET Trainee",
                "Build automated Selenium, Playwright, and API test suites for US-based healthcare and enterprise clients.",
                "Enosis Solutions", "Dhaka, Bangladesh", EmploymentType.FULL_TIME, "50,000 - 65,000 BDT/month",
                today.plusDays(20), JobStatus.OPEN, verifiedAlumni.get(9));
        saveJobIfMissing(existingTitles, "Embedded Systems & IoT Intern",
                "Hands-on internship in firmware development (C/C++, STM32, RTOS) for smart consumer electronics.",
                "Samsung R&D Institute Bangladesh", "Dhaka, Bangladesh", EmploymentType.INTERNSHIP, "28,000 BDT/month",
                today.plusDays(35), JobStatus.OPEN, verifiedAlumni.get(10));
        saveJobIfMissing(existingTitles, "Software Engineer (Java & PostgreSQL)",
                "Design and optimize web applications serving millions of healthcare providers across North America.",
                "Therap (BD) Ltd.", "Dhaka, Bangladesh", EmploymentType.FULL_TIME, "65,000 - 85,000 BDT/month",
                today.plusDays(40), JobStatus.OPEN, verifiedAlumni.get(11));
        saveJobIfMissing(existingTitles, "Research Assistant - Smart Grid & Renewable Energy",
                "Part-time funded research position for final-year KUET ECE/CSE students working on solar microgrid simulation.",
                "KUET Research Lab", "Khulna, Bangladesh", EmploymentType.PART_TIME, "18,000 BDT/month",
                today.plusDays(18), JobStatus.OPEN, verifiedAlumni.get(2));
        saveJobIfMissing(existingTitles, "Remote Cloud & DevOps Associate",
                "Manage Docker, Kubernetes, and GitHub Actions CI/CD pipelines for distributed engineering teams.",
                "Google Cloud Partner Network", "Remote", EmploymentType.REMOTE, "90,000 - 120,000 BDT/month",
                today.plusDays(28), JobStatus.OPEN, verifiedAlumni.get(0));
        saveJobIfMissing(existingTitles, "Junior Structural Design Consultant",
                "Short-term contract supporting seismic and wind load analysis for industrial structures in Chattogram.",
                "KUET Civil Consultancy Cell", "Chattogram, Bangladesh", EmploymentType.CONTRACT, "45,000 BDT/month",
                today.plusDays(5), JobStatus.CLOSED, verifiedAlumni.get(4));
    }

    private void saveJobIfMissing(Set<String> existingTitles, String title, String description, String company,
                                  String location, EmploymentType type, String salary, LocalDate deadline,
                                  JobStatus status, User owner) {
        if (!existingTitles.add(title)) {
            return;
        }
        Job job = new Job();
        job.setTitle(title);
        job.setDescription(description);
        job.setCompanyName(company);
        job.setLocation(location);
        job.setEmploymentType(type);
        job.setSalaryInfo(salary);
        job.setApplicationDeadline(deadline);
        job.setStatus(status);
        job.setPostedBy(owner);
        jobRepository.save(job);
    }

    private List<Event> seedEventsIfEmpty(List<User> verifiedAlumni, User admin) {
        if (verifiedAlumni.size() < 10) {
            return eventRepository.findAll();
        }
        Set<String> existingTitles = eventRepository.findAll().stream()
                .map(Event::getTitle)
                .collect(Collectors.toCollection(HashSet::new));
        LocalDateTime now = LocalDateTime.now();

        saveEventIfMissing(existingTitles, "KUET Annual Career Fair & Industry Meetup 2026",
                "Connect directly with recruiters and KUET alumni from Brain Station 23, bKash, Enosis, Samsung R&D, and Therap BD.",
                EventType.CAREER_FAIR, "KUET Central Auditorium, Khulna", now.plusDays(20), now.plusDays(15), 250, admin);
        saveEventIfMissing(existingTitles, "Spring Boot & Microservices Architecture Workshop",
                "Hands-on technical workshop covering production REST APIs, PostgreSQL optimization, and Docker deployment.",
                EventType.WORKSHOP, "CSE Seminar Room, KUET", now.plusDays(12), now.plusDays(10), 80, verifiedAlumni.get(7));
        saveEventIfMissing(existingTitles, "Higher Studies & Global Scholarship Seminar",
                "Guidance on GRE, IELTS, SOP writing, and securing funded MSc/PhD positions in North America, Europe, and Japan.",
                EventType.SEMINAR, "SWC Seminar Hall, KUET", now.plusDays(16), now.plusDays(13), 150, verifiedAlumni.get(1));
        saveEventIfMissing(existingTitles, "Sustainable Energy & Smart Grid Symposium",
                "Keynote talks by KUET faculty and industry engineers on Bangladesh's renewable energy roadmap.",
                EventType.SEMINAR, "Academic Building, KUET", now.plusDays(25), now.plusDays(20), 120, verifiedAlumni.get(2));
        saveEventIfMissing(existingTitles, "Cracking Technical Interviews in Top BD Tech Companies",
                "Live online webinar with KUET alumni engineers sharing system design and coding interview tips.",
                EventType.WEBINAR, "Online (Zoom)", now.plusDays(9), now.plusDays(7), 300, verifiedAlumni.get(8));
        saveEventIfMissing(existingTitles, "KUET Alumni Grand Homecoming & Networking Night",
                "Annual reunion bringing together graduates from 2k01 to 2k20 batches.",
                EventType.REUNION, "KUET Central Field & Auditorium", now.plusDays(40), now.plusDays(32), 500, admin);

        return eventRepository.findAll();
    }

    private void saveEventIfMissing(Set<String> existingTitles, String title, String description, EventType type,
                                    String location, LocalDateTime eventDate, LocalDateTime regDeadline,
                                    int capacity, User creator) {
        if (!existingTitles.add(title)) {
            return;
        }
        Event event = new Event();
        event.setTitle(title);
        event.setDescription(description);
        event.setEventType(type);
        event.setLocation(location);
        event.setEventDate(eventDate);
        event.setRegistrationDeadline(regDeadline);
        event.setMaxCapacity(capacity);
        event.setStatus(EventStatus.UPCOMING);
        event.setCreatedBy(creator);
        eventRepository.save(event);
    }

    private void seedEventRegistrationsIfEmpty(List<Event> events, List<User> students) {
        if (eventRegistrationRepository.count() > 0 || events.size() < 3 || students.size() < 6) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            EventRegistration reg = new EventRegistration();
            reg.setEvent(events.get(i % 3));
            reg.setUser(students.get(i));
            reg.setStatus(RegistrationStatus.REGISTERED);
            eventRegistrationRepository.save(reg);
        }
    }

    private void seedKnowledgePostsIfEmpty(List<User> verifiedAlumni, User admin) {
        if (verifiedAlumni.size() < 11) {
            return;
        }
        Set<String> existingTitles = knowledgePostRepository.findAll().stream()
                .map(KnowledgePost::getTitle)
                .collect(Collectors.toCollection(HashSet::new));
        saveKnowledgePostIfMissing(existingTitles, "Roadmap to Cracking Software Engineering Interviews in Bangladesh",
                "Practical preparation strategy covering DSA, OOP, SQL, and Spring Boot projects for KUET undergrads.",
                "Start with strong fundamentals in data structures, algorithms, and relational databases. Build 2-3 clean end-to-end projects using Spring Boot or modern web stacks, write unit/integration tests, and practice explaining architecture trade-offs.",
                PostCategory.INTERVIEW_PREP, PostStatus.PUBLISHED, verifiedAlumni.get(7));
        saveKnowledgePostIfMissing(existingTitles, "From KUET CSE to Google Singapore: My Journey",
                "Lessons learned on competitive programming, open-source contributions, and distributed systems.",
                "Consistent problem-solving during undergrad years at KUET builds strong analytical thinking. Combine algorithmic practice with real-world system design and clean code habits.",
                PostCategory.ALUMNI_STORY, PostStatus.PUBLISHED, verifiedAlumni.get(0));
        saveKnowledgePostIfMissing(existingTitles, "Transitioning from Hardware & ECE to Embedded AI",
                "How KUET ECE and EEE students can prepare for R&D roles in consumer electronics.",
                "Focus on C/C++, RTOS, signal processing, and edge ML frameworks. Participating in robotics and hardware projects at KUET provides an immediate edge in R&D interviews.",
                PostCategory.CAREER_ADVICE, PostStatus.PUBLISHED, verifiedAlumni.get(10));
        saveKnowledgePostIfMissing(existingTitles, "FinTech Engineering Trends in Bangladesh",
                "Inside high-throughput payment systems, microservices reliability, and observability.",
                "Bangladesh's digital financial ecosystem processes millions of transactions daily. Understanding idempotency, database indexing, and fault tolerance is essential for backend engineers.",
                PostCategory.INDUSTRY_INSIGHTS, PostStatus.PUBLISHED, verifiedAlumni.get(8));
        saveKnowledgePostIfMissing(existingTitles, "KUET Research & Innovation Highlights 2026",
                "Overview of ongoing faculty-student research grants and national engineering competitions.",
                "KUET departments continue to lead national innovation in smart grids, resilient civil infrastructure, and industrial automation.",
                PostCategory.CAMPUS_NEWS, PostStatus.PUBLISHED, admin);
        saveKnowledgePostIfMissing(existingTitles, "Draft: Guide to Writing Effective Technical Resumes",
                "Upcoming checklist for final-year KUET students preparing their 1-page PDF CV.",
                "Draft notes on quantifying project impact, highlighting internships, and avoiding common formatting mistakes.",
                PostCategory.CAREER_ADVICE, PostStatus.DRAFT, verifiedAlumni.get(9));
    }

    private void saveKnowledgePostIfMissing(Set<String> existingTitles, String title, String summary, String content,
                                            PostCategory category, PostStatus status, User author) {
        if (!existingTitles.add(title)) {
            return;
        }
        KnowledgePost post = new KnowledgePost();
        post.setTitle(title);
        post.setSummary(summary);
        post.setContent(content);
        post.setCategory(category);
        post.setStatus(status);
        post.setAuthor(author);
        if (status == PostStatus.PUBLISHED) {
            post.setPublishedAt(LocalDateTime.now());
        }
        knowledgePostRepository.save(post);
    }

    private void seedAnnouncementsIfEmpty(User admin) {
        Set<String> existingTitles = announcementRepository.findAll().stream()
                .map(Announcement::getTitle)
                .collect(Collectors.toCollection(HashSet::new));
        saveAnnouncementIfMissing(existingTitles, "KUET Annual Career Fair 2026 — Registration Open",
                "All final-year and pre-final-year students are invited to register for the KUET Annual Career Fair 2026 via the Events portal.",
                PostStatus.PUBLISHED, true, admin);
        saveAnnouncementIfMissing(existingTitles, "Official Alumni Identity Verification Guidelines",
                "Graduated KUET alumni are requested to submit their Student Roll ID and academic verification document through the Verification Portal to unlock job and event posting privileges.",
                PostStatus.PUBLISHED, true, admin);
        saveAnnouncementIfMissing(existingTitles, "New Internship Opportunities Posted for 2k20 & 2k21 Batches",
                "Several partner tech and engineering firms led by KUET alumni have posted paid internship openings. Visit the Jobs portal and upload your PDF resume (max 2 MB).",
                PostStatus.PUBLISHED, false, admin);
        saveAnnouncementIfMissing(existingTitles, "Scheduled Maintenance Notice (Draft)",
                "Internal draft notice for upcoming database backup window.",
                PostStatus.DRAFT, false, admin);
    }

    private void saveAnnouncementIfMissing(Set<String> existingTitles, String title, String content,
                                           PostStatus status, boolean pinned, User admin) {
        if (!existingTitles.add(title)) {
            return;
        }
        Announcement announcement = new Announcement();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setStatus(status);
        announcement.setPinned(pinned);
        announcement.setCreatedBy(admin);
        if (status == PostStatus.PUBLISHED) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcementRepository.save(announcement);
    }

    private void seedNotificationsIfEmpty(List<User> verifiedAlumni, List<User> students, List<Event> events) {
        if (notificationRepository.count() > 0 || verifiedAlumni.isEmpty() || students.isEmpty()) {
            return;
        }
        saveNotification(verifiedAlumni.get(0), NotificationType.ALUMNI_VERIFICATION_APPROVED,
                "Alumni Verification Approved",
                "Your KUET alumni profile has been verified. You can now post jobs, host events, and publish Knowledge Hub articles.",
                "/alumni/exclusive", true);

        if (!events.isEmpty()) {
            for (int i = 0; i < Math.min(3, students.size()); i++) {
                Event ev = events.get(i % events.size());
                saveNotification(students.get(i), NotificationType.EVENT_REGISTRATION_CONFIRMED,
                        "Event Registration Confirmed",
                        "Your seat is confirmed for \"" + ev.getTitle() + "\".",
                        "/events/" + ev.getId(), false);
            }
        }
    }

    private void saveNotification(User recipient, NotificationType type, String title, String message,
                                  String referenceUrl, boolean read) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceUrl(referenceUrl);
        notification.setRead(read);
        notificationRepository.save(notification);
    }
}
