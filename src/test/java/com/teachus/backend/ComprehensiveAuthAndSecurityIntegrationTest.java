package com.teachus.backend;

import com.teachus.backend.config.JwtProperties;
import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import com.teachus.backend.security.JwtService;
import com.teachus.backend.security.TeachUsUserDetails;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ComprehensiveAuthAndSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtProperties jwtProperties;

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

    private static final String PASS = "TestPass@123";

    private User student1User;
    private User lockedUser;
    private User inactiveCollegeUser;
    private College college1;
    private College college2;
    private Student college2Student;
    private Parent parent1;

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

        college1 = createCollege("CLG-01", "College One", true);
        college2 = createCollege("CLG-02", "College Two", true);
        College inactiveCollege = createCollege("CLG-OFF", "Inactive College", false);

        Department d1 = createDept(college1, "CSE");
        Course c1 = createCourse(college1, d1, "BTECH-CSE");
        AcademicYear ay1 = createAy(college1);
        Semester s1 = createSem(c1, ay1, 5);

        Department d2 = createDept(college2, "IT");
        Course c2 = createCourse(college2, d2, "BTECH-IT");
        AcademicYear ay2 = createAy(college2);
        Semester s2 = createSem(c2, ay2, 3);

        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();
        String hash = passwordEncoder.encode(PASS);

        student1User = createUser("USR-STU-1001", college1, stuRole, "student1", "student1@teachus.edu", "Aarav Sharma", hash, true, false, null);
        Student stu1 = createStudent(student1User, college1, d1, c1, ay1, s1, "ENR-1001");

        User par1User = createUser("USR-PAR-2001", college1, parRole, "parent1", "parent1@teachus.edu", "Rajesh Sharma", hash, true, false, null);
        parent1 = createParent(par1User, college1);
        link(stu1, parent1);

        createUser("USR-STU-9999", college1, stuRole, "inactive1", "inactive1@teachus.edu", "Inactive", hash, false, false, null);
        lockedUser = createUser("USR-STU-8888", college1, stuRole, "locked1", "locked1@teachus.edu", "Locked", hash, true, true, Instant.now().plus(30, ChronoUnit.MINUTES));
        inactiveCollegeUser = createUser("USR-STU-7777", inactiveCollege, stuRole, "offcollege1", "off@teachus.edu", "Off College", hash, true, false, null);

        User c2StuUser = createUser("USR-STU-C2-1", college2, stuRole, "c2student", "c2student@teachus.edu", "C2 Student", hash, true, false, null);
        college2Student = createStudent(c2StuUser, college2, d2, c2, ay2, s2, "ENR-C2-1");
    }

    @Test
    void loginValidation_emptyMissingAndInvalidRole_return400ValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"   \",\"password\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"" + PASS + "\",\"expectedRole\":\"SUPERADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.expectedRole").exists());
    }

    @Test
    void login_wrongPasswordOnDeactivatedOrLockedAccount_doesNotEnumerateStatus() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"inactive1\",\"password\":\"WrongPass1\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"locked1\",\"password\":\"WrongPass1\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"locked1\",\"password\":\"" + PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"offcollege1\",\"password\":\"" + PASS + "\",\"expectedRole\":\"STUDENT\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_DEACTIVATED"));
    }

    @Test
    void bruteForceProtection_cannotBeBypassedByAlternatingUsernameAndEmail() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"student1\",\"password\":\"Wrong@999\"}"))
                    .andExpect(status().isUnauthorized());
        }
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"student1@teachus.edu\",\"password\":\"Wrong@999\"}"))
                    .andExpect(status().isUnauthorized());
        }

        // Now even switching back to username with the real password must be blocked (429)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"" + PASS + "\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void jwtValidation_rejectsExpiredTamperedAndWrongTokenType() throws Exception {
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setSecret(jwtProperties.getSecret());
        expiredProps.setIssuer(jwtProperties.getIssuer());
        expiredProps.setAccessTokenExpirationSeconds(-10);
        expiredProps.setRefreshTokenExpirationSeconds(600);
        JwtService expiredJwtService = new JwtService(expiredProps);
        String expiredAccess = expiredJwtService.generateAccessToken(new TeachUsUserDetails(student1User)).token();

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + expiredAccess))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer invalid.jwt.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));

        // Login normally to get real access & refresh tokens
        JsonNode login = login("student1", PASS, "STUDENT");
        String access = login.get("accessToken").asString();
        String refresh = login.get("refreshToken").asString();

        // Refresh token used as Bearer token on protected endpoint must be rejected
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));

        // Access token passed to /auth/refresh must be rejected
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + access + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("TOKEN_REVOKED"));
    }

    @Test
    void lockingOrDeactivatingUserMidSession_blocksRefreshAndAccessTokens() throws Exception {
        JsonNode login = login("student1", PASS, "STUDENT");
        String access = login.get("accessToken").asString();
        String refresh = login.get("refreshToken").asString();

        student1User.setAccountLocked(true);
        student1User.setLockedUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
        userRepository.save(student1User);

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("SESSION_EXPIRED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));
    }

    @Test
    void passwordResetAndChangePassword_preventOtpReplayAndSamePasswordReuse() throws Exception {
        // Issue first OTP, then second OTP -> first OTP must become invalid
        MvcResult firstForgot = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String firstVerifToken = objectMapper.readTree(firstForgot.getResponse().getContentAsString())
                .get("data").get("verificationToken").asString();

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(otpDispatcher, atLeastOnce()).dispatchPasswordResetOtp(anyString(), anyString(), otpCaptor.capture());
        String firstOtp = otpCaptor.getValue();

        MvcResult secondForgot = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String secondVerifToken = objectMapper.readTree(secondForgot.getResponse().getContentAsString())
                .get("data").get("verificationToken").asString();
        verify(otpDispatcher, atLeastOnce()).dispatchPasswordResetOtp(anyString(), anyString(), otpCaptor.capture());
        String secondOtp = otpCaptor.getValue();

        // First OTP token was invalidated when second was issued
        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1\",\"otp\":\"" + firstOtp + "\",\"verificationToken\":\"" + firstVerifToken + "\"}"))
                .andExpect(status().isBadRequest());

        // Second OTP succeeds once
        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1\",\"otp\":\"" + secondOtp + "\",\"verificationToken\":\"" + secondVerifToken + "\"}"))
                .andExpect(status().isOk());

        // Replay of the same verified OTP must fail
        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"student1\",\"otp\":\"" + secondOtp + "\",\"verificationToken\":\"" + secondVerifToken + "\"}"))
                .andExpect(status().isBadRequest());

        // Authenticated change-password validates current password & rejects reusing same password
        String token = login("student1", PASS, "STUDENT").get("accessToken").asString();
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Wrong@123\",\"newPassword\":\"NewPass@2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASS + "\",\"newPassword\":\"" + PASS + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASS + "\",\"newPassword\":\"UpdatedPass@2026\"}"))
                .andExpect(status().isOk());

        assertThat(passwordEncoder.matches("UpdatedPass@2026", userRepository.findById(student1User.getId()).orElseThrow().getPasswordHash())).isTrue();
    }

    @Test
    void securityChecks_sqlInjectionErrorHandlingCorsAndCrossCollegeIsolation() throws Exception {
        // SQLi attempt in login
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"' OR '1'='1\",\"password\":\"' OR '1'='1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                .andExpect(content().string(not(containsString("SQL"))));

        // Wrong Content-Type -> 415 (not 500)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("username=student1"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("BAD_REQUEST"));

        // Unauthenticated DELETE on POST-only endpoint -> 401
        mockMvc.perform(delete("/api/v1/auth/login"))
                .andExpect(status().isUnauthorized());

        String stuToken = login("student1", PASS, "STUDENT").get("accessToken").asString();

        // Authenticated wrong HTTP method -> 405
        mockMvc.perform(delete("/api/v1/auth/me").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isMethodNotAllowed());

        // Unknown endpoint while authenticated -> 404 (not 500)
        mockMvc.perform(get("/api/v1/does-not-exist").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));

        // CORS allowed vs disallowed
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        // Cross-college student mapping must still be rejected by ParentPortalService & excluded from /auth/login and /auth/me wards
        link(college2Student, parent1);
        JsonNode par1Login = login("parent1", PASS, "PARENT");
        assertThat(par1Login.get("wards")).hasSize(1);
        assertThat(par1Login.get("wards").get(0).get("studentId").asString()).isEqualTo("USR-STU-1001");
        String par1Token = par1Login.get("accessToken").asString();
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + par1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wards.length()").value(1))
                .andExpect(jsonPath("$.data.wards[0].studentId").value("USR-STU-1001"));
        mockMvc.perform(get("/api/v1/parent/wards/USR-STU-C2-1/profile")
                        .header("Authorization", "Bearer " + par1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));
    }

    private JsonNode login(String username, String password, String expectedRole) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"expectedRole\":\"" + expectedRole + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    private College createCollege(String code, String name, boolean active) {
        College c = new College();
        c.setCode(code);
        c.setName(name);
        c.setTimezone("Asia/Kolkata");
        c.setDateFormat("dd MMM yyyy");
        c.setTimeFormat("hh:mm a");
        c.setMinAttendancePercentage(new BigDecimal("75.00"));
        c.setActive(active);
        return collegeRepository.save(c);
    }

    private Department createDept(College c, String code) {
        Department d = new Department();
        d.setCollege(c);
        d.setCode(code);
        d.setName(code + " Dept");
        return departmentRepository.save(d);
    }

    private Course createCourse(College col, Department d, String code) {
        Course c = new Course();
        c.setCollege(col);
        c.setDepartment(d);
        c.setCode(code);
        c.setName(code);
        c.setDurationYears(4);
        return courseRepository.save(c);
    }

    private AcademicYear createAy(College col) {
        AcademicYear ay = new AcademicYear();
        ay.setCollege(col);
        ay.setLabel("2025-2026");
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay.setCurrentYear(true);
        return academicYearRepository.save(ay);
    }

    private Semester createSem(Course c, AcademicYear ay, int num) {
        Semester s = new Semester();
        s.setCourse(c);
        s.setAcademicYear(ay);
        s.setSemesterNumber(num);
        s.setLabel("Semester " + num);
        s.setCurrentSemester(true);
        return semesterRepository.save(s);
    }

    private User createUser(String publicId, College college, Role role, String username, String email,
                            String displayName, String hash, boolean active, boolean locked, Instant lockedUntil) {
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
        u.setAccountLocked(locked);
        u.setLockedUntil(lockedUntil);
        return userRepository.save(u);
    }

    private Student createStudent(User u, College col, Department d, Course c, AcademicYear ay, Semester s, String enr) {
        Student st = new Student();
        st.setUser(u);
        st.setCollege(col);
        st.setDepartment(d);
        st.setCourse(c);
        st.setAcademicYear(ay);
        st.setSemester(s);
        st.setEnrollmentNumber(enr);
        st.setRollNumber("R-" + enr);
        st.setClassDivision("A");
        st.setCanEditContactDetails(true);
        st.setAttendancePercentage(new BigDecimal("82.00"));
        return studentRepository.save(st);
    }

    private Parent createParent(User u, College col) {
        Parent p = new Parent();
        p.setUser(u);
        p.setCollege(col);
        p.setRelationLabel("Father");
        return parentRepository.save(p);
    }

    private void link(Student s, Parent p) {
        StudentParentMapping m = new StudentParentMapping();
        m.setStudent(s);
        m.setParent(p);
        m.setRelationship("Father");
        m.setPrimaryContact(true);
        m.setActive(true);
        mappingRepository.save(m);
    }
}
