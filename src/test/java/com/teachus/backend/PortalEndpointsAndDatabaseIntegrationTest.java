package com.teachus.backend;

import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import com.teachus.backend.service.OtpDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortalEndpointsAndDatabaseIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private CollegeRepository collegeRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private ParentRepository parentRepository;
    @Autowired private StudentParentMappingRepository mappingRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private RevokedTokenRepository revokedTokenRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private LoginAttemptRepository loginAttemptRepository;
    @Autowired private UserFcmTokenRepository fcmTokenRepository;
    @Autowired private PlatformTransactionManager transactionManager;

    @MockitoBean
    private OtpDispatcher otpDispatcher;

    private static final String PASS = "TestPass@123";

    private College college;
    private Department dept;
    private Course course;
    private AcademicYear ay;
    private Semester sem;
    private Student stu1;
    private Parent par1;

    @BeforeEach
    void setUp() {
        fcmTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        revokedTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        loginAttemptRepository.deleteAll();
        mappingRepository.deleteAll();
        studentRepository.deleteAll();
        parentRepository.deleteAll();
        userRepository.deleteAll();
        semesterRepository.deleteAll();
        academicYearRepository.deleteAll();
        courseRepository.deleteAll();
        departmentRepository.deleteAll();
        collegeRepository.deleteAll();

        college = new College();
        college.setCode("CLG-01");
        college.setName("Teach Us Institute");
        college.setTimezone("Asia/Kolkata");
        college.setDateFormat("dd MMM yyyy");
        college.setTimeFormat("hh:mm a");
        college.setMinAttendancePercentage(new BigDecimal("75.00"));
        college.setActive(true);
        college = collegeRepository.save(college);

        dept = new Department();
        dept.setCollege(college);
        dept.setCode("CSE");
        dept.setName("Computer Science");
        dept = departmentRepository.save(dept);

        course = new Course();
        course.setCollege(college);
        course.setDepartment(dept);
        course.setCode("BTECH");
        course.setName("B.Tech CSE");
        course.setDurationYears(4);
        course = courseRepository.save(course);

        ay = new AcademicYear();
        ay.setCollege(college);
        ay.setLabel("2025-26");
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay.setCurrentYear(true);
        ay = academicYearRepository.save(ay);

        sem = new Semester();
        sem.setCourse(course);
        sem.setAcademicYear(ay);
        sem.setSemesterNumber(5);
        sem.setLabel("Semester 5");
        sem.setCurrentSemester(true);
        sem = semesterRepository.save(sem);

        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();
        String hash = passwordEncoder.encode(PASS);

        User stu1User = createUser("USR-STU-1001", stuRole, "student1", "student1@teachus.edu", "Aarav Sharma", hash);
        stu1 = createStudent(stu1User, "ENR-1001", "CS-1");

        User stu2User = createUser("USR-STU-1002", stuRole, "student2", "student2@teachus.edu", "Diya Verma", hash);
        createStudent(stu2User, "ENR-1002", "CS-2");

        User par1User = createUser("USR-PAR-2001", parRole, "parent1", "parent1@teachus.edu", "Rajesh Sharma", hash);
        par1 = new Parent();
        par1.setUser(par1User);
        par1.setCollege(college);
        par1.setRelationLabel("Father");
        par1 = parentRepository.save(par1);

        StudentParentMapping spm = new StudentParentMapping();
        spm.setStudent(stu1);
        spm.setParent(par1);
        spm.setRelationship("Father");
        spm.setPrimaryContact(true);
        spm.setActive(true);
        mappingRepository.save(spm);
    }

    @Test
    void studentProfileEndpoints_crudValidationDuplicateEmailAndEditPermission() throws Exception {
        String stuToken = login("student1", "STUDENT").get("accessToken").asString();

        mockMvc.perform(get("/api/v1/student/profile").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("USR-STU-1001"))
                .andExpect(jsonPath("$.data.canEditContactDetails").value(true));

        // Valid update including blank alternatePhone
        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+91-9876543210\",\"alternatePhone\":\"\",\"email\":\"aarav.new@teachus.edu\",\"address\":\"New Hostel Room 12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("aarav.new@teachus.edu"))
                .andExpect(jsonPath("$.data.phone").value("+91-9876543210"));

        // Invalid phone / script tag -> 400 VALIDATION_ERROR
        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"<script>alert(1)</script>\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Duplicate email belonging to student2 -> 409 DUPLICATE_RESOURCE
        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student2@teachus.edu\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));

        // When canEditContactDetails is disabled -> 403 ROLE_FORBIDDEN
        stu1.setCanEditContactDetails(false);
        studentRepository.save(stu1);

        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":\"Blocked Edit\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));
    }

    @Test
    void parentProfileDashboardAndFcmTokenEndpoints_workAndValidateInput() throws Exception {
        String parToken = login("parent1", "PARENT").get("accessToken").asString();

        mockMvc.perform(get("/api/v1/parent/dashboard").header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeWard.studentId").value("USR-STU-1001"));

        mockMvc.perform(get("/api/v1/parent/profile").header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("USR-PAR-2001"))
                .andExpect(jsonPath("$.data.wards[0].studentId").value("USR-STU-1001"));

        mockMvc.perform(put("/api/v1/parent/profile")
                        .header("Authorization", "Bearer " + parToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+91-9123456789\",\"email\":\"parent1.updated@teachus.edu\",\"address\":\"Updated Residence\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("parent1.updated@teachus.edu"))
                .andExpect(jsonPath("$.data.address").value("Updated Residence"));

        mockMvc.perform(post("/api/v1/notifications/fcm-token")
                        .header("Authorization", "Bearer " + parToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"fcm-token-abc-123\",\"platform\":\"android\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertThat(fcmTokenRepository.count()).isEqualTo(1);

        // Blank FCM token -> 400
        mockMvc.perform(post("/api/v1/notifications/fcm-token")
                        .header("Authorization", "Bearer " + parToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    void databaseConstraints_enforceForeignKeysNullsAndUniqueness() {
        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();

        // Null required field
        User missingEmail = new User();
        missingEmail.setPublicId("USR-NULL-1");
        missingEmail.setCollege(college);
        missingEmail.setRole(stuRole);
        missingEmail.setUsername("nulluser");
        missingEmail.setDisplayName("Null");
        missingEmail.setPasswordHash("hash");
        assertThatThrownBy(() -> userRepository.saveAndFlush(missingEmail))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Duplicate enrollment number
        User extra = createUser("USR-STU-1003", stuRole, "student3", "student3@teachus.edu", "S3", "hash");
        Student dupEnr = new Student();
        dupEnr.setUser(extra);
        dupEnr.setCollege(college);
        dupEnr.setDepartment(dept);
        dupEnr.setCourse(course);
        dupEnr.setAcademicYear(ay);
        dupEnr.setSemester(sem);
        dupEnr.setEnrollmentNumber("ENR-1001");
        dupEnr.setRollNumber("CS-3");
        assertThatThrownBy(() -> studentRepository.saveAndFlush(dupEnr))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Duplicate student-parent mapping
        StudentParentMapping dupMap = new StudentParentMapping();
        dupMap.setStudent(stu1);
        dupMap.setParent(par1);
        dupMap.setRelationship("Father");
        assertThatThrownBy(() -> mappingRepository.saveAndFlush(dupMap))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void transactionRollback_revertsChangesOnRuntimeException() {
        long initialUsers = userRepository.count();
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
            createUser("USR-ROLLBACK-1", stuRole, "rollback1", "rollback1@teachus.edu", "Rollback User", "hash");
            throw new IllegalStateException("Simulated mid-transaction failure");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(userRepository.count()).isEqualTo(initialUsers);
        assertThat(userRepository.findByIdentifier("rollback1")).isEmpty();
    }

    private JsonNode login(String username, String role) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASS + "\",\"expectedRole\":\"" + role + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    private User createUser(String publicId, Role role, String username, String email, String displayName, String hash) {
        User u = new User();
        u.setPublicId(publicId);
        u.setCollege(college);
        u.setRole(role);
        u.setUsername(username);
        u.setEmail(email);
        u.setDisplayName(displayName);
        u.setPhone("+91-9999900000");
        u.setPasswordHash(hash);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Student createStudent(User u, String enr, String roll) {
        Student s = new Student();
        s.setUser(u);
        s.setCollege(college);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setAcademicYear(ay);
        s.setSemester(sem);
        s.setEnrollmentNumber(enr);
        s.setRollNumber(roll);
        s.setClassDivision("A");
        s.setCanEditContactDetails(true);
        s.setAttendancePercentage(new BigDecimal("86.50"));
        return studentRepository.save(s);
    }
}
