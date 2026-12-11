package com.teachus.backend;

import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import com.teachus.backend.service.AcademicFileStorageService;
import com.teachus.backend.service.FcmPushGateway;
import com.teachus.backend.service.NotificationService;
import com.teachus.backend.service.OtpDispatcher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicModulesIntegrationTest {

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

    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentSubjectEnrollmentRepository enrollmentRepository;
    @Autowired private AttendancePolicyRepository attendancePolicyRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private AttendanceRecordRepository attendanceRecordRepository;
    @Autowired private TimetableSlotRepository timetableSlotRepository;
    @Autowired private ExamRepository examRepository;
    @Autowired private ExamConfirmationRepository examConfirmationRepository;
    @Autowired private ExamResultRepository examResultRepository;
    @Autowired private NoticeRepository noticeRepository;
    @Autowired private NoticeReadRepository noticeReadRepository;
    @Autowired private StudyMaterialRepository studyMaterialRepository;
    @Autowired private NotificationRepository notificationRepository;

    @Autowired private AcademicFileStorageService fileStorageService;
    @Autowired private NotificationService notificationService;

    @MockitoBean
    private OtpDispatcher otpDispatcher;

    @MockitoBean
    private FcmPushGateway fcmPushGateway;

    private static final String PASS = "TestPass@123";

    private College college1;
    private College college2;
    private Student stu1;
    private Student stu2;
    private Student otherCollegeStu;
    private Parent par1;
    private User facultyUser;
    private Subject subOs;
    private Subject subDbms;
    private Subject subOtherCollege;
    private Exam upcomingExam;
    private Notice collegeNotice;
    private Notice classNoticeDivA;
    private Notice otherCollegeNotice;
    private StudyMaterial osMaterial;
    private StudyMaterial otherCollegeMaterial;
    private Notification stu1Notification;
    private Notification stu2Notification;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        cleanAllTables();

        when(fcmPushGateway.sendPush(anyString(), anyString(), anyString(), anyMap())).thenReturn(true);

        college1 = createCollege("CLG-01", "Teach Us Institute");
        college2 = createCollege("CLG-02", "Other College");

        Department cse1 = createDepartment(college1, "CSE", "Computer Science");
        Department ece1 = createDepartment(college1, "ECE", "Electronics");
        Department cse2 = createDepartment(college2, "CSE", "Computer Science");

        Course btechCse1 = createCourse(college1, cse1, "BTECH-CSE", "B.Tech CSE");
        Course btechEce1 = createCourse(college1, ece1, "BTECH-ECE", "B.Tech ECE");
        Course btechCse2 = createCourse(college2, cse2, "BTECH-CSE2", "B.Tech CSE");

        AcademicYear ay1 = createAcademicYear(college1, "2025-2026");
        AcademicYear ay2 = createAcademicYear(college2, "2025-2026");

        Semester sem5Cse = createSemester(btechCse1, ay1, 5, "Semester 5");
        Semester sem3Ece = createSemester(btechEce1, ay1, 3, "Semester 3");
        Semester sem5C2 = createSemester(btechCse2, ay2, 5, "Semester 5");

        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();
        Role facRole = roleRepository.findByName(Role.RoleName.FACULTY).orElseThrow();

        User uStu1 = createUser("USR-S1", college1, stuRole, "stu1", "stu1@teachus.edu", "Aarav Sharma");
        stu1 = createStudent(uStu1, college1, cse1, btechCse1, ay1, sem5Cse, "ENR-01", "CS-01", "Division A");

        User uStu2 = createUser("USR-S2", college1, stuRole, "stu2", "stu2@teachus.edu", "Diya Verma");
        stu2 = createStudent(uStu2, college1, ece1, btechEce1, ay1, sem3Ece, "ENR-02", "EC-02", "Division B");

        User uStuOther = createUser("USR-S3", college2, stuRole, "stu3", "stu3@other.edu", "Karan Patel");
        otherCollegeStu = createStudent(uStuOther, college2, cse2, btechCse2, ay2, sem5C2, "ENR-03", "CS-03", "Division A");

        User uPar1 = createUser("USR-P1", college1, parRole, "par1", "par1@teachus.edu", "Rajesh Sharma");
        par1 = createParent(uPar1, college1, "Father");
        link(stu1, par1, "Father");

        facultyUser = createUser("USR-F1", college1, facRole, "fac1", "fac1@teachus.edu", "Dr. Kavita Rao");

        AttendancePolicyEntity policy = new AttendancePolicyEntity();
        policy.setCollege(college1);
        policy.setMinimumPercentage(new BigDecimal("75.00"));
        policy.setCountMedicalAsPresent(true);
        policy.setCountOnDutyAsPresent(true);
        policy.setPresentWeight(new BigDecimal("1.00"));
        policy.setLateWeight(new BigDecimal("0.50"));
        policy.setOnDutyWeight(new BigDecimal("1.00"));
        policy.setExcusedWeight(new BigDecimal("1.00"));
        policy.setMedicalWeight(new BigDecimal("1.00"));
        policy.setAbsentWeight(new BigDecimal("0.00"));
        attendancePolicyRepository.save(policy);

        subOs = createSubject("SUB-OS", college1, cse1, btechCse1, sem5Cse, "CS501", "Operating Systems", "Dr. Kavita Rao");
        subDbms = createSubject("SUB-DBMS", college1, cse1, btechCse1, sem5Cse, "CS502", "DBMS", "Prof. Nikhil Joshi");
        Subject subEc = createSubject("SUB-DSP", college1, ece1, btechEce1, sem3Ece, "EC301", "DSP", "Dr. Menon");
        subOtherCollege = createSubject("SUB-C2", college2, cse2, btechCse2, sem5C2, "CS599", "Other OS", "Prof. X");

        enroll(stu1, subOs);
        enroll(stu1, subDbms);
        enroll(stu2, subEc);
        enroll(otherCollegeStu, subOtherCollege);

        today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        // stu1 attendance: CS501 -> 2 PRESENT, 1 LATE (2.5 / 3 = 83.3%); CS502 -> 1 PRESENT, 1 ABSENT, 1 CANCELLED (1 / 2 = 50.0% shortage!)
        // Overall: 3.5 / 5 = 70.0% (< 75% shortage alert)
        seedAtt(college1, stu1, subOs, today.minusDays(5), "09:00", "10:00", "PRESENT", false);
        seedAtt(college1, stu1, subOs, today.minusDays(3), "09:00", "10:00", "PRESENT", false);
        seedAtt(college1, stu1, subOs, today.minusDays(1), "09:00", "10:00", "LATE", false);
        seedAtt(college1, stu1, subDbms, today.minusDays(4), "10:15", "11:15", "PRESENT", false);
        seedAtt(college1, stu1, subDbms, today.minusDays(2), "10:15", "11:15", "ABSENT", false);
        seedAtt(college1, stu1, subDbms, today.minusDays(1), "11:15", "12:15", "PRESENT", true); // Cancelled session excluded

        // Timetable: slot for today + changed slot on another day of week
        String otherDay = today.getDayOfWeek().name().equals("MONDAY") ? "TUESDAY" : "MONDAY";
        createSlot("TT-TODAY", college1, btechCse1, sem5Cse, subOs, "Division A",
                today.getDayOfWeek().name(), today, "09:00", "10:00", "CSE-301", "SCHEDULED", false, null);
        createSlot("TT-CHANGED", college1, btechCse1, sem5Cse, subDbms, "Division A",
                otherDay, null, "11:00", "12:00", "CSE-305", "RESCHEDULED", true, "Room changed to CSE-305");

        // Exams & Results
        upcomingExam = createExam("EXM-UP-1", college1, btechCse1, sem5Cse, subOs,
                "OS End Sem Exam", "FINAL", "UPCOMING", today.plusDays(10), true);
        Exam completedExam = createExam("EXM-CMP-1", college1, btechCse1, sem5Cse, subDbms,
                "DBMS Mid Term", "MID_TERM", "COMPLETED", today.minusDays(15), false);

        ExamResult resDbms = new ExamResult();
        resDbms.setPublicId("RES-1");
        resDbms.setCollege(college1);
        resDbms.setStudent(stu1);
        resDbms.setSemester(sem5Cse);
        resDbms.setSubject(subDbms);
        resDbms.setExam(completedExam);
        resDbms.setExamSessionName("Mid-Term 2026");
        resDbms.setExamType("MID_TERM");
        resDbms.setMaxMarks(50);
        resDbms.setPassingMarks(20);
        resDbms.setObtainedMarks(42);
        resDbms.setGrade("A");
        resDbms.setPassed(true);
        resDbms.setRemarks("Very good");
        resDbms.setPublishedAt(Instant.now().minus(5, ChronoUnit.DAYS));
        examResultRepository.save(resDbms);

        // Files for notice attachment & study material
        String noticeKey = "test-notices/n1.pdf";
        long noticeBytes = fileStorageService.writeSamplePdfIfMissing(
                noticeKey, "Notice Attachment", "Controller of Exams", List.of("Exam timetable attached."));
        String matKey = "test-materials/os-unit1.pdf";
        long matBytes = fileStorageService.writeSamplePdfIfMissing(
                matKey, "OS Unit 1 Notes", "Dr. Kavita Rao", List.of("Processes and threads."));
        String matOtherKey = "test-materials/other-col.pdf";
        long matOtherBytes = fileStorageService.writeSamplePdfIfMissing(
                matOtherKey, "Other College PDF", "Prof X", List.of("Restricted."));

        collegeNotice = createNotice("NTC-1", college1, null, null, null, null,
                "Exam Hall Guidelines", "Bring hall ticket", "EXAMINATION", "Exam Cell",
                Instant.now().minus(1, ChronoUnit.HOURS), "guidelines.pdf", "PDF", noticeBytes, noticeKey);
        classNoticeDivA = createNotice("NTC-2", college1, cse1, btechCse1, sem5Cse, "Division A",
                "Division A Lab Deadline", "Submit OS lab", "CLASS", "Dr. Kavita Rao",
                Instant.now().minus(2, ChronoUnit.HOURS), null, null, 0L, null);
        // Should NOT be visible to stu1 (Division B)
        createNotice("NTC-DIVB", college1, cse1, btechCse1, sem5Cse, "Division B",
                "Division B Only", "Only Div B", "CLASS", "Dr. Kavita Rao",
                Instant.now().minus(3, ChronoUnit.HOURS), null, null, 0L, null);
        // Should NOT be visible to college1 users
        otherCollegeNotice = createNotice("NTC-C2", college2, cse2, btechCse2, sem5C2, null,
                "College 2 Notice", "Restricted", "COLLEGE", "Admin C2",
                Instant.now(), null, null, 0L, null);

        osMaterial = createMaterial("MAT-1", college1, btechCse1, sem5Cse, subOs,
                "OS Unit 1", "Processes", "Dr. Kavita Rao", today.minusDays(1), "os_unit1.pdf", "PDF", matBytes, matKey);
        otherCollegeMaterial = createMaterial("MAT-C2", college2, btechCse2, sem5C2, subOtherCollege,
                "Other OS", "Restricted", "Prof X", today.minusDays(1), "other.pdf", "PDF", matOtherBytes, matOtherKey);

        stu1Notification = notificationService.createAndDispatch(
                uStu1, "Exam Scheduled", "Confirm OS Exam", "EXAM", "EXAMS", upcomingExam.getPublicId());
        stu2Notification = notificationService.createAndDispatch(
                uStu2, "ECE Alert", "Attendance alert", "ATTENDANCE", "ATTENDANCE", uStu2.getPublicId());
    }

    @AfterEach
    void tearDown() {
        cleanAllTables();
    }

    private void cleanAllTables() {
        notificationRepository.deleteAll();
        noticeReadRepository.deleteAll();
        noticeRepository.deleteAll();
        studyMaterialRepository.deleteAll();
        examResultRepository.deleteAll();
        examConfirmationRepository.deleteAll();
        examRepository.deleteAll();
        timetableSlotRepository.deleteAll();
        attendanceRecordRepository.deleteAll();
        attendanceSessionRepository.deleteAll();
        attendancePolicyRepository.deleteAll();
        enrollmentRepository.deleteAll();
        subjectRepository.deleteAll();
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
    }

    @Test
    void attendanceOverviewAndHistory_calculatesWeightedStatsShortageAndFilters() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");

        mockMvc.perform(get("/api/v1/attendance/overview")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalLectures").value(5))
                .andExpect(jsonPath("$.data.presentLectures").value(3))
                .andExpect(jsonPath("$.data.absentLectures").value(1))
                .andExpect(jsonPath("$.data.otherLectures").value(1))
                .andExpect(jsonPath("$.data.overallPercentage").value(70.0))
                .andExpect(jsonPath("$.data.hasShortageAlert").value(true))
                .andExpect(jsonPath("$.data.policy.minimumPercentage").value(75.0))
                .andExpect(jsonPath("$.data.subjects.length()").value(2))
                .andExpect(jsonPath("$.data.monthlyTrend.length()").isNotEmpty());

        mockMvc.perform(get("/api/v1/attendance/history")
                        .param("subjectId", subOs.getPublicId())
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    void timetable_returnsTodayAndChangedSlotWithExactIsChangedJsonKey() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");

        mockMvc.perform(get("/api/v1/timetable")
                        .param("date", today.toString())
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("TT-TODAY"))
                .andExpect(jsonPath("$.data[0].isChanged").value(false));

        mockMvc.perform(get("/api/v1/timetable")
                        .param("weekOffset", "0")
                        .param("subjectId", subDbms.getPublicId())
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("TT-CHANGED"))
                .andExpect(jsonPath("$.data[0].isChanged").value(true))
                .andExpect(jsonPath("$.data[0].changeAlertNote").value("Room changed to CSE-305"));
    }

    @Test
    void examsAndResults_supportConfirmationGradeCalculationAndParentRestriction() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");
        String parToken = loginAndGetAccessToken("par1", "PARENT");

        // Student confirms exam
        mockMvc.perform(post("/api/v1/exams/" + upcomingExam.getPublicId() + "/confirm")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.confirmedByStudent").value(true))
                .andExpect(jsonPath("$.data.seatNumber").isNotEmpty());

        // Parent CANNOT confirm exam (STUDENT only)
        mockMvc.perform(post("/api/v1/exams/" + upcomingExam.getPublicId() + "/confirm")
                        .header("Authorization", "Bearer " + parToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\": true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        // Parent CAN view linked ward's exams and results
        mockMvc.perform(get("/api/v1/exams")
                        .param("studentId", stu1.getUser().getPublicId())
                        .param("status", "COMPLETED")
                        .header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].obtainedMarks").value(42))
                .andExpect(jsonPath("$.data[0].grade").value("A"));

        mockMvc.perform(get("/api/v1/results")
                        .param("studentId", stu1.getUser().getPublicId())
                        .header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMaxMarks").value(50))
                .andExpect(jsonPath("$.data.totalMarksObtained").value(42))
                .andExpect(jsonPath("$.data.overallPercentage").value(84.0))
                .andExpect(jsonPath("$.data.semesters[0].subjects[0].subjectCode").value("CS502"));
    }

    @Test
    void noticesAndMaterials_supportScopingFilteringReadTrackingAndPdfDownload() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");

        // Division B and College 2 notices must NOT be returned
        mockMvc.perform(get("/api/v1/notices")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].read").value(false))
                .andExpect(jsonPath("$.data[0].attachmentEndpoint").value("notices/NTC-1/attachment"));

        // Mark notice read
        mockMvc.perform(post("/api/v1/notices/" + collegeNotice.getPublicId() + "/read")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notices")
                        .param("category", "EXAMINATION")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].read").value(true));

        // Download notice PDF attachment
        MvcResult attResult = mockMvc.perform(get("/api/v1/notices/" + collegeNotice.getPublicId() + "/attachment")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(attResult.getResponse().getContentAsByteArray(), StandardCharsets.US_ASCII))
                .startsWith("%PDF-1.4");

        // Study materials filter by semester="5" (Android spinner value) and download PDF
        mockMvc.perform(get("/api/v1/materials")
                        .param("semester", "5")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].semester").value("5"))
                .andExpect(jsonPath("$.data[0].downloadEndpoint").value("materials/MAT-1/download"));

        MvcResult matResult = mockMvc.perform(get("/api/v1/materials/" + osMaterial.getPublicId() + "/download")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(matResult.getResponse().getContentAsByteArray(), StandardCharsets.US_ASCII))
                .startsWith("%PDF-1.4");
    }

    @Test
    void notificationsAndFcmRegistration_enforceUserOwnershipAndMarkRead() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");

        // Register FCM token and verify notification service calls FcmPushGateway
        mockMvc.perform(post("/api/v1/notifications/fcm-token")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"fcm-token-abc-123456\",\"platform\":\"ANDROID\"}"))
                .andExpect(status().isOk());

        notificationService.createAndDispatch(
                stu1.getUser(), "Notice Posted", "Read new circular", "NOTICE", "NOTICES", collegeNotice.getPublicId());
        verify(fcmPushGateway).sendPush(anyString(), anyString(), anyString(), anyMap());

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].read").value(false));

        mockMvc.perform(post("/api/v1/notifications/" + stu1Notification.getPublicId() + "/read")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk());

        // IDOR check: stu1 cannot mark stu2's notification as read
        mockMvc.perform(post("/api/v1/notifications/" + stu2Notification.getPublicId() + "/read")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));
    }

    @Test
    void dashboards_populateLiveAcademicSectionsForStudentAndParent() throws Exception {
        String stuToken = loginAndGetAccessToken("stu1", "STUDENT");
        String parToken = loginAndGetAccessToken("par1", "PARENT");

        mockMvc.perform(get("/api/v1/student/dashboard")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overallAttendancePercentage").value(70.0))
                .andExpect(jsonPath("$.data.attendanceShortage").value(true))
                .andExpect(jsonPath("$.data.todayLecturesCount").value(1))
                .andExpect(jsonPath("$.data.unreadNoticesCount").value(2))
                .andExpect(jsonPath("$.data.upcomingExamTitle").value("OS End Sem Exam"))
                .andExpect(jsonPath("$.data.todayTimetable.length()").value(1))
                .andExpect(jsonPath("$.data.recentAttendance.length()").value(6))
                .andExpect(jsonPath("$.data.recentNotices.length()").value(2))
                .andExpect(jsonPath("$.data.latestMaterials.length()").value(1))
                .andExpect(jsonPath("$.data.upcomingExams.length()").value(1))
                .andExpect(jsonPath("$.data.recentNotifications.length()").value(1));

        mockMvc.perform(get("/api/v1/parent/dashboard")
                        .header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeWard.studentId").value("USR-S1"))
                .andExpect(jsonPath("$.data.activeWard.todayLecturesCount").value(1))
                .andExpect(jsonPath("$.data.activeWard.unreadNoticesCount").value(2))
                .andExpect(jsonPath("$.data.activeWard.upcomingExamsCount").value(1))
                .andExpect(jsonPath("$.data.todayTimetable.length()").value(1))
                .andExpect(jsonPath("$.data.upcomingExams.length()").value(1));
    }

    @Test
    void authorizationAndIsolation_rejectCrossStudentUnlinkedWardCrossCollegeAndFaculty() throws Exception {
        String stu1Token = loginAndGetAccessToken("stu1", "STUDENT");
        String par1Token = loginAndGetAccessToken("par1", "PARENT");
        String facToken = loginAndGetAccessToken("fac1", "FACULTY");

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/attendance/overview"))
                .andExpect(status().isUnauthorized());

        // Student1 requesting Student2's attendance -> 403
        mockMvc.perform(get("/api/v1/attendance/overview")
                        .param("studentId", stu2.getUser().getPublicId())
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        // Parent1 requesting unlinked Student2's results -> 403
        mockMvc.perform(get("/api/v1/results")
                        .param("studentId", stu2.getUser().getPublicId())
                        .header("Authorization", "Bearer " + par1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ROLE_FORBIDDEN"));

        // Cross-college notice attachment & material download -> 403
        mockMvc.perform(get("/api/v1/notices/" + otherCollegeNotice.getPublicId() + "/read")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isMethodNotAllowed()); // sanity check

        mockMvc.perform(post("/api/v1/notices/" + otherCollegeNotice.getPublicId() + "/read")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/materials/" + otherCollegeMaterial.getPublicId() + "/download")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isForbidden());

        // Faculty cannot call student/parent academic endpoint -> 403
        mockMvc.perform(get("/api/v1/timetable")
                        .header("Authorization", "Bearer " + facToken))
                .andExpect(status().isForbidden());

        // Cross-college student trying stu1 exam confirm -> 403
        String otherStuToken = loginAndGetAccessToken("stu3", "STUDENT");
        mockMvc.perform(post("/api/v1/exams/" + upcomingExam.getPublicId() + "/confirm")
                        .header("Authorization", "Bearer " + otherStuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmed\":true}"))
                .andExpect(status().isForbidden());
    }

    private String loginAndGetAccessToken(String username, String role) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PASS + "\",\"expectedRole\":\"" + role + "\"}";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asString();
    }

    private College createCollege(String code, String name) {
        College c = new College();
        c.setCode(code);
        c.setName(name);
        c.setTimezone("Asia/Kolkata");
        c.setDateFormat("dd MMM yyyy");
        c.setTimeFormat("hh:mm a");
        c.setMinAttendancePercentage(new BigDecimal("75.00"));
        c.setActive(true);
        return collegeRepository.save(c);
    }

    private Department createDepartment(College c, String code, String name) {
        Department d = new Department();
        d.setCollege(c);
        d.setCode(code);
        d.setName(name);
        return departmentRepository.save(d);
    }

    private Course createCourse(College c, Department d, String code, String name) {
        Course course = new Course();
        course.setCollege(c);
        course.setDepartment(d);
        course.setCode(code);
        course.setName(name);
        course.setDurationYears(4);
        return courseRepository.save(course);
    }

    private AcademicYear createAcademicYear(College c, String label) {
        AcademicYear ay = new AcademicYear();
        ay.setCollege(c);
        ay.setLabel(label);
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay.setCurrentYear(true);
        return academicYearRepository.save(ay);
    }

    private Semester createSemester(Course course, AcademicYear ay, int num, String label) {
        Semester sem = new Semester();
        sem.setCourse(course);
        sem.setAcademicYear(ay);
        sem.setSemesterNumber(num);
        sem.setLabel(label);
        sem.setCurrentSemester(true);
        return semesterRepository.save(sem);
    }

    private User createUser(String publicId, College c, Role role, String username, String email, String displayName) {
        User u = new User();
        u.setPublicId(publicId);
        u.setCollege(c);
        u.setRole(role);
        u.setUsername(username);
        u.setEmail(email);
        u.setDisplayName(displayName);
        u.setPhone("+91-9000000001");
        u.setPasswordHash(passwordEncoder.encode(PASS));
        u.setActive(true);
        return userRepository.save(u);
    }

    private Student createStudent(User u, College c, Department d, Course course, AcademicYear ay, Semester sem,
                                  String enr, String roll, String division) {
        Student s = new Student();
        s.setUser(u);
        s.setCollege(c);
        s.setDepartment(d);
        s.setCourse(course);
        s.setAcademicYear(ay);
        s.setSemester(sem);
        s.setEnrollmentNumber(enr);
        s.setRollNumber(roll);
        s.setClassDivision(division);
        s.setAttendancePercentage(new BigDecimal("85.00"));
        return studentRepository.save(s);
    }

    private Parent createParent(User u, College c, String relation) {
        Parent p = new Parent();
        p.setUser(u);
        p.setCollege(c);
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

    private Subject createSubject(String pubId, College c, Department d, Course course, Semester sem,
                                  String code, String name, String faculty) {
        Subject s = new Subject();
        s.setPublicId(pubId);
        s.setCollege(c);
        s.setDepartment(d);
        s.setCourse(course);
        s.setSemester(sem);
        s.setCode(code);
        s.setName(name);
        s.setFacultyName(faculty);
        s.setCredits(4);
        return subjectRepository.save(s);
    }

    private void enroll(Student s, Subject sub) {
        StudentSubjectEnrollment e = new StudentSubjectEnrollment();
        e.setStudent(s);
        e.setSubject(sub);
        e.setActive(true);
        enrollmentRepository.save(e);
    }

    private void seedAtt(College c, Student s, Subject sub, LocalDate date, String start, String end, String status, boolean cancelled) {
        AttendanceSession ses = new AttendanceSession();
        ses.setPublicId("SES-" + sub.getCode() + "-" + date + "-" + start.replace(":", ""));
        ses.setCollege(c);
        ses.setSubject(sub);
        ses.setSemester(s.getSemester());
        ses.setClassDivision(s.getClassDivision());
        ses.setSessionDate(date);
        ses.setStartTime(start);
        ses.setEndTime(end);
        ses.setFacultyName(sub.getFacultyName());
        ses.setCancelled(cancelled);
        ses = attendanceSessionRepository.save(ses);

        AttendanceRecord rec = new AttendanceRecord();
        rec.setPublicId("REC-" + s.getRollNumber() + "-" + ses.getId());
        rec.setCollege(c);
        rec.setSession(ses);
        rec.setStudent(s);
        rec.setStatus(status);
        attendanceRecordRepository.save(rec);
    }

    private void createSlot(String pubId, College c, Course course, Semester sem, Subject sub, String div,
                            String dow, LocalDate date, String start, String end, String room, String status, boolean changed, String note) {
        TimetableSlot slot = new TimetableSlot();
        slot.setPublicId(pubId);
        slot.setCollege(c);
        slot.setCourse(course);
        slot.setSemester(sem);
        slot.setSubject(sub);
        slot.setClassDivision(div);
        slot.setDayOfWeek(dow);
        slot.setSlotDate(date);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setFacultyName(sub.getFacultyName());
        slot.setClassroom(room);
        slot.setStatus(status);
        slot.setChanged(changed);
        slot.setChangeAlertNote(note);
        timetableSlotRepository.save(slot);
    }

    private Exam createExam(String pubId, College c, Course course, Semester sem, Subject sub,
                            String title, String type, String status, LocalDate date, boolean reqConf) {
        Exam e = new Exam();
        e.setPublicId(pubId);
        e.setCollege(c);
        e.setCourse(course);
        e.setSemester(sem);
        e.setSubject(sub);
        e.setTitle(title);
        e.setExamType(type);
        e.setStatus(status);
        e.setExamDate(date);
        e.setStartTime("10:00");
        e.setEndTime("13:00");
        e.setVenue("Hall A");
        e.setMaxMarks(100);
        e.setPassingMarks(40);
        e.setRequiresConfirmation(reqConf);
        return examRepository.save(e);
    }

    private Notice createNotice(String pubId, College c, Department d, Course course, Semester sem, String div,
                                String title, String desc, String cat, String auth, Instant pubAt,
                                String attName, String attType, long attSize, String attKey) {
        Notice n = new Notice();
        n.setPublicId(pubId);
        n.setCollege(c);
        n.setDepartment(d);
        n.setCourse(course);
        n.setSemester(sem);
        n.setClassDivision(div);
        n.setTitle(title);
        n.setDescription(desc);
        n.setCategory(cat);
        n.setPublishingAuthority(auth);
        n.setPublishedAt(pubAt);
        n.setAttachmentName(attName);
        n.setAttachmentType(attType);
        n.setAttachmentSizeBytes(attSize);
        n.setAttachmentStorageKey(attKey);
        return noticeRepository.save(n);
    }

    private StudyMaterial createMaterial(String pubId, College c, Course course, Semester sem, Subject sub,
                                         String title, String desc, String fac, LocalDate date,
                                         String fileName, String fileType, long size, String key) {
        StudyMaterial m = new StudyMaterial();
        m.setPublicId(pubId);
        m.setCollege(c);
        m.setCourse(course);
        m.setSemester(sem);
        m.setSubject(sub);
        m.setTitle(title);
        m.setDescription(desc);
        m.setFacultyName(fac);
        m.setUploadedDate(date);
        m.setFileName(fileName);
        m.setFileType(fileType);
        m.setFileSizeBytes(size);
        m.setStorageKey(key);
        m.setActive(true);
        return studyMaterialRepository.save(m);
    }
}
