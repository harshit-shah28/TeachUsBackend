package com.teachus.backend;

import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import com.teachus.backend.service.OtpDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndRbacIntegrationTest {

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

    @MockitoBean
    private OtpDispatcher otpDispatcher;

    private static final String TEST_PASS = "TestPass@123";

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

        College college = new College();
        college.setCode("CLG-IT");
        college.setName("Teach Us Engineering College");
        college.setTimezone("Asia/Kolkata");
        college.setDateFormat("dd MMM yyyy");
        college.setTimeFormat("hh:mm a");
        college.setMinAttendancePercentage(new BigDecimal("75.00"));
        college.setActive(true);
        college = collegeRepository.save(college);

        Department cse = new Department();
        cse.setCollege(college);
        cse.setCode("CSE");
        cse.setName("Computer Science");
        cse = departmentRepository.save(cse);

        Course course = new Course();
        course.setCollege(college);
        course.setDepartment(cse);
        course.setCode("BTECH-CSE");
        course.setName("B.Tech CSE");
        course.setDurationYears(4);
        course = courseRepository.save(course);

        AcademicYear ay = new AcademicYear();
        ay.setCollege(college);
        ay.setLabel("2025-2026");
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay.setCurrentYear(true);
        ay = academicYearRepository.save(ay);

        Semester sem = new Semester();
        sem.setCourse(course);
        sem.setAcademicYear(ay);
        sem.setSemesterNumber(5);
        sem.setLabel("Semester 5");
        sem.setCurrentSemester(true);
        sem = semesterRepository.save(sem);

        Role studentRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parentRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();
        Role facultyRole = roleRepository.findByName(Role.RoleName.FACULTY).orElseThrow();
        Role adminRole = roleRepository.findByName(Role.RoleName.ADMIN).orElseThrow();

        String hash = passwordEncoder.encode(TEST_PASS);

        User stu1User = createUser("USR-STU-1001", college, studentRole, "student1", "student1@teachus.edu", "Aarav Sharma", hash, true);
        Student stu1 = createStudent(stu1User, college, cse, course, ay, sem, "ENR-1001", "85.50");

        User stu2User = createUser("USR-STU-1002", college, studentRole, "student2", "student2@teachus.edu", "Diya Verma", hash, true);
        Student stu2 = createStudent(stu2User, college, cse, course, ay, sem, "ENR-1002", "72.00");

        User par1User = createUser("USR-PAR-2001", college, parentRole, "parent1", "parent1@teachus.edu", "Rajesh Sharma", hash, true);
        Parent par1 = createParent(par1User, college, "Father");
        link(stu1, par1, "Father");

        User par2User = createUser("USR-PAR-2002", college, parentRole, "parent2", "parent2@teachus.edu", "Meera Verma", hash, true);
        Parent par2 = createParent(par2User, college, "Mother");
        link(stu2, par2, "Mother");

        createUser("USR-FAC-3001", college, facultyRole, "faculty1", "faculty1@teachus.edu", "Dr. Rao", hash, true);
        createUser("USR-ADM-4001", college, adminRole, "admin1", "admin1@teachus.edu", "Admin User", hash, true);
        createUser("USR-STU-9999", college, studentRole, "inactive1", "inactive1@teachus.edu", "Inactive User", hash, false);
    }

    private User createUser(String publicId, College college, Role role, String username, String email, String displayName, String hash, boolean active) {
        User u = new User();
        u.setPublicId(publicId);
        u.setCollege(college);
        u.setRole(role);
        u.setUsername(username);
        u.setEmail(email);
        u.setDisplayName(displayName);
        u.setPhone("+91-9999900000");
        u.setPasswordHash(hash);
        u.setActive(active);
        return userRepository.save(u);
    }

    private Student createStudent(User user, College college, Department dept, Course course, AcademicYear ay, Semester sem, String enr, String pct) {
        Student s = new Student();
        s.setUser(user);
        s.setCollege(college);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setAcademicYear(ay);
        s.setSemester(sem);
        s.setEnrollmentNumber(enr);
        s.setRollNumber("R-" + enr);
        s.setClassDivision("A");
        s.setCanEditContactDetails(true);
        s.setAttendancePercentage(new BigDecimal(pct));
        return studentRepository.save(s);
    }

    private Parent createParent(User user, College college, String relation) {
        Parent p = new Parent();
        p.setUser(user);
        p.setCollege(college);
        p.setRelationLabel(relation);
        return parentRepository.save(p);
    }

    private void link(Student s, Parent p, String rel) {
        StudentParentMapping m = new StudentParentMapping();
        m.setStudent(s);
        m.setParent(p);
        m.setRelationship(rel);
        m.setPrimaryContact(true);
        m.setActive(true);
        mappingRepository.save(m);
    }
    private JsonNode loginAndReadData(String username, String password, String expectedRole) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"expectedRole\":" +
                (expectedRole == null ? "null" : "\"" + expectedRole + "\"") + "}";
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    @Test
    void loginSuccess_studentAndParentWithWards() throws Exception {
        JsonNode stuData = loginAndReadData("student1", TEST_PASS, "STUDENT");
        assertThat(stuData.get("accessToken").asString()).isNotBlank();
        assertThat(stuData.get("refreshToken").asString()).isNotBlank();
        assertThat(stuData.get("role").asString()).isEqualTo("STUDENT");
        assertThat(stuData.get("userId").asString()).isEqualTo("USR-STU-1001");

        JsonNode parData = loginAndReadData("parent1@teachus.edu", TEST_PASS, "PARENT");
        assertThat(parData.get("role").asString()).isEqualTo("PARENT");
        assertThat(parData.get("activeWardId").asString()).isEqualTo("USR-STU-1001");
        assertThat(parData.get("wards").size()).isEqualTo(1);
    }

    @Test
    void loginWrongPassword_triggersBruteForceLockoutAndStandardErrorSchema() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"student1\",\"password\":\"Wrong@999\",\"expectedRole\":\"STUDENT\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                    .andExpect(jsonPath("$.timestamp").isNotEmpty())
                    .andExpect(content().string(not(containsString("Exception"))))
                    .andExpect(content().string(not(containsString("SELECT"))));
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"" + TEST_PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void loginRoleMismatchAndInactiveAccount_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"faculty1\",\"password\":\"" + TEST_PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin1\",\"password\":\"" + TEST_PASS + "\",\"expectedRole\":\"PARENT\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"inactive1\",\"password\":\"" + TEST_PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_DEACTIVATED"));
    }

    @Test
    void authMe_refreshRotationAndLogoutRevocation() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));

        JsonNode login = loginAndReadData("student1", TEST_PASS, "STUDENT");
        String access1 = login.get("accessToken").asString();
        String refresh1 = login.get("refreshToken").asString();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + access1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("student1"))
                .andExpect(jsonPath("$.data.studentProfile.enrollmentNumber").value("ENR-1001"));

        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();
        JsonNode refreshed = objectMapper.readTree(refreshRes.getResponse().getContentAsString()).get("data");
        String access2 = refreshed.get("accessToken").asString();
        String refresh2 = refreshed.get("refreshToken").asString();

        // Reuse of rotated refresh token must fail and revoke all active refresh tokens
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("TOKEN_REVOKED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("TOKEN_REVOKED"));

        // Logout revokes access token immediately
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + access2))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + access2))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));
    }

    @Test
    void forgotPasswordVerifyOtpAndResetPassword_endToEnd() throws Exception {
        MvcResult forgotRes = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1@teachus.edu\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationToken").isNotEmpty())
                .andReturn();
        String verificationToken = objectMapper.readTree(forgotRes.getResponse().getContentAsString())
                .get("data").get("verificationToken").asString();

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(otpDispatcher, atLeastOnce()).dispatchPasswordResetOtp(anyString(), anyString(), otpCaptor.capture());
        String otp = otpCaptor.getValue();

        MvcResult verifyRes = mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1@teachus.edu\",\"otp\":\"" + otp + "\",\"verificationToken\":\"" + verificationToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resetToken").isNotEmpty())
                .andReturn();
        String resetToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString())
                .get("data").get("resetToken").asString();

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resetToken\":\"" + resetToken + "\",\"newPassword\":\"NewStrong@2026\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"" + TEST_PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isUnauthorized());

        loginAndReadData("student1", "NewStrong@2026", "STUDENT");
    }

    @Test
    void rbacAndParentWardIsolation_enforcedAcrossAllRoles() throws Exception {
        String stuToken = loginAndReadData("student1", TEST_PASS, "STUDENT").get("accessToken").asString();
        String par1Token = loginAndReadData("parent1", TEST_PASS, "PARENT").get("accessToken").asString();
        String facToken = loginAndReadData("faculty1", TEST_PASS, "FACULTY").get("accessToken").asString();
        String admToken = loginAndReadData("admin1", TEST_PASS, "ADMIN").get("accessToken").asString();

        mockMvc.perform(get("/api/v1/student/dashboard").header("Authorization", "Bearer " + stuToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/parent/wards").header("Authorization", "Bearer " + stuToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/faculty/status").header("Authorization", "Bearer " + stuToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/status").header("Authorization", "Bearer " + stuToken)).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/parent/wards").header("Authorization", "Bearer " + par1Token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/student/dashboard").header("Authorization", "Bearer " + par1Token)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/parent/wards/USR-STU-1001/profile").header("Authorization", "Bearer " + par1Token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/parent/wards/USR-STU-1002/profile").header("Authorization", "Bearer " + par1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));
        mockMvc.perform(get("/api/v1/parent/dashboard").param("wardId", "USR-STU-1002").header("Authorization", "Bearer " + par1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        mockMvc.perform(get("/api/v1/faculty/status").header("Authorization", "Bearer " + facToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/status").header("Authorization", "Bearer " + facToken)).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/status").header("Authorization", "Bearer " + admToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/faculty/status").header("Authorization", "Bearer " + admToken)).andExpect(status().isOk());
    }

    @Test
    void openApiAndActuatorHealth_accessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/auth/login")))
                .andExpect(content().string(containsString("/api/v1/auth/me")));
    }
}
