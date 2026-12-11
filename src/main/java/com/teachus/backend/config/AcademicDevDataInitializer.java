package com.teachus.backend.config;

import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import com.teachus.backend.service.AcademicFileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@Order(2)
@Profile({"dev", "prod"})
@ConditionalOnProperty(name = "teachus.dev.seed-enabled", havingValue = "true")
@RequiredArgsConstructor
public class AcademicDevDataInitializer implements ApplicationRunner {

    private final SubjectRepository subjectRepository;
    private final StudentSubjectEnrollmentRepository enrollmentRepository;
    private final AttendancePolicyRepository attendancePolicyRepository;
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final TimetableSlotRepository timetableSlotRepository;
    private final ExamRepository examRepository;
    private final ExamConfirmationRepository examConfirmationRepository;
    private final ExamResultRepository examResultRepository;
    private final NoticeRepository noticeRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final NotificationRepository notificationRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final AcademicFileStorageService fileStorageService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (subjectRepository.count() > 0 || studentRepository.count() == 0) {
            return;
        }

        Student stu1 = studentRepository.findByEnrollmentNumber("TU2025CSE001").orElse(null);
        Student stu2 = studentRepository.findByEnrollmentNumber("TU2025ECE002").orElse(null);
        if (stu1 == null || stu2 == null) {
            return;
        }

        College college = stu1.getCollege();
        if (attendancePolicyRepository.findByCollegeId(college.getId()).isEmpty()) {
            AttendancePolicyEntity policy = new AttendancePolicyEntity();
            policy.setCollege(college);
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
        }

        // CSE Sem 5 subjects for student1
        Subject cs501 = createSubject("SUB-CS501", college, stu1.getDepartment(), stu1.getCourse(), stu1.getSemester(),
                "CS501", "Operating Systems", "Dr. Kavita Rao", 4);
        Subject cs502 = createSubject("SUB-CS502", college, stu1.getDepartment(), stu1.getCourse(), stu1.getSemester(),
                "CS502", "Database Management Systems", "Prof. Nikhil Joshi", 4);
        Subject cs503 = createSubject("SUB-CS503", college, stu1.getDepartment(), stu1.getCourse(), stu1.getSemester(),
                "CS503", "Computer Networks", "Dr. Ananya Deshmukh", 4);
        Subject cs504 = createSubject("SUB-CS504", college, stu1.getDepartment(), stu1.getCourse(), stu1.getSemester(),
                "CS504", "Software Engineering", "Prof. Vikram Kulkarni", 3);

        // ECE Sem 3 subjects for student2
        Subject ec301 = createSubject("SUB-EC301", college, stu2.getDepartment(), stu2.getCourse(), stu2.getSemester(),
                "EC301", "Digital Signal Processing", "Dr. Suresh Menon", 4);
        Subject ec302 = createSubject("SUB-EC302", college, stu2.getDepartment(), stu2.getCourse(), stu2.getSemester(),
                "EC302", "Analog Circuits", "Prof. Priya Nair", 4);

        enroll(stu1, cs501);
        enroll(stu1, cs502);
        enroll(stu1, cs503);
        enroll(stu1, cs504);

        enroll(stu2, ec301);
        enroll(stu2, ec302);

        LocalDate today = LocalDate.now(ZoneId.of(college.getTimezone()));

        // Attendance sessions & records for stu1 (healthy overall ~87%, CS503 slightly lower for analytics richness)
        seedAttendance(college, stu1, cs501, today.minusDays(18), "09:00", "10:00", "Process Scheduling", "PRESENT", null);
        seedAttendance(college, stu1, cs501, today.minusDays(14), "09:00", "10:00", "Memory Paging", "PRESENT", null);
        seedAttendance(college, stu1, cs501, today.minusDays(10), "09:00", "10:00", "Deadlocks", "PRESENT", null);
        seedAttendance(college, stu1, cs501, today.minusDays(5), "09:00", "10:00", "File Systems", "PRESENT", null);

        seedAttendance(college, stu1, cs502, today.minusDays(17), "10:15", "11:15", "Normalization", "PRESENT", null);
        seedAttendance(college, stu1, cs502, today.minusDays(13), "10:15", "11:15", "B+ Trees", "ON_DUTY", "TechFest coordination");
        seedAttendance(college, stu1, cs502, today.minusDays(8), "10:15", "11:15", "Transactions & ACID", "PRESENT", null);
        seedAttendance(college, stu1, cs502, today.minusDays(3), "10:15", "11:15", "Query Optimization", "LATE", "Arrived 10 mins late");

        seedAttendance(college, stu1, cs503, today.minusDays(16), "11:30", "12:30", "TCP Congestion Control", "PRESENT", null);
        seedAttendance(college, stu1, cs503, today.minusDays(11), "11:30", "12:30", "Routing Protocols", "ABSENT", null);
        seedAttendance(college, stu1, cs503, today.minusDays(6), "11:30", "12:30", "DNS & HTTP/3", "PRESENT", null);
        seedAttendance(college, stu1, cs503, today.minusDays(2), "11:30", "12:30", "TLS Handshake", "PRESENT", null);

        seedAttendance(college, stu1, cs504, today.minusDays(15), "14:00", "15:00", "Agile Architecture", "PRESENT", null);
        seedAttendance(college, stu1, cs504, today.minusDays(9), "14:00", "15:00", "Design Patterns", "MEDICAL", "Approved medical certificate");
        seedAttendance(college, stu1, cs504, today.minusDays(4), "14:00", "15:00", "CI/CD Pipelines", "PRESENT", null);
        seedAttendance(college, stu1, cs504, today.minusDays(1), "14:00", "15:00", "Integration Testing", "PRESENT", null);

        // Attendance sessions for stu2 (below 75% to exercise shortage alert & multi-ward isolation)
        seedAttendance(college, stu2, ec301, today.minusDays(12), "09:00", "10:00", "Z-Transform", "PRESENT", null);
        seedAttendance(college, stu2, ec301, today.minusDays(8), "09:00", "10:00", "FFT Algorithms", "ABSENT", null);
        seedAttendance(college, stu2, ec301, today.minusDays(4), "09:00", "10:00", "FIR Filters", "ABSENT", null);
        seedAttendance(college, stu2, ec302, today.minusDays(7), "10:15", "11:15", "Op-Amp Feedback", "PRESENT", null);
        seedAttendance(college, stu2, ec302, today.minusDays(2), "10:15", "11:15", "Oscillators", "ABSENT", null);

        // Timetable slots for stu1 (Mon-Sat + special Sunday revision if today is Sunday)
        createTimetableSlot("TT-CS-MON-1", college, stu1.getCourse(), stu1.getSemester(), cs501, "Division A",
                "MONDAY", null, "09:00", "10:00", cs501.getFacultyName(), "CSE-301", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-MON-2", college, stu1.getCourse(), stu1.getSemester(), cs502, "Division A",
                "MONDAY", null, "10:15", "11:15", cs502.getFacultyName(), "CSE-302", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-TUE-1", college, stu1.getCourse(), stu1.getSemester(), cs503, "Division A",
                "TUESDAY", null, "09:00", "10:00", cs503.getFacultyName(), "CSE-304", "RESCHEDULED", true, "Moved from CSE-301 to CSE-304");
        createTimetableSlot("TT-CS-TUE-2", college, stu1.getCourse(), stu1.getSemester(), cs504, "Division A",
                "TUESDAY", null, "11:30", "12:30", cs504.getFacultyName(), "CSE-Lab-2", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-WED-1", college, stu1.getCourse(), stu1.getSemester(), cs501, "Division A",
                "WEDNESDAY", null, "09:00", "10:00", cs501.getFacultyName(), "CSE-301", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-WED-2", college, stu1.getCourse(), stu1.getSemester(), cs503, "Division A",
                "WEDNESDAY", null, "14:00", "15:00", cs503.getFacultyName(), "Network-Lab", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-THU-1", college, stu1.getCourse(), stu1.getSemester(), cs502, "Division A",
                "THURSDAY", null, "10:15", "11:15", cs502.getFacultyName(), "DBMS-Lab", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-FRI-1", college, stu1.getCourse(), stu1.getSemester(), cs504, "Division A",
                "FRIDAY", null, "09:00", "10:00", cs504.getFacultyName(), "CSE-302", "SCHEDULED", false, null);
        createTimetableSlot("TT-CS-SAT-1", college, stu1.getCourse(), stu1.getSemester(), cs501, "Division A",
                "SATURDAY", null, "10:00", "11:00", cs501.getFacultyName(), "Seminar-Hall", "SCHEDULED", false, null);
        if (today.getDayOfWeek() == DayOfWeek.SUNDAY) {
            createTimetableSlot("TT-CS-SUN-1", college, stu1.getCourse(), stu1.getSemester(), cs502, "Division A",
                    "SUNDAY", today, "10:00", "11:30", cs502.getFacultyName(), "Online-Room-A", "SCHEDULED", true, "Extra exam preparation clinic");
        }

        // Timetable slots for stu2
        createTimetableSlot("TT-EC-MON-1", college, stu2.getCourse(), stu2.getSemester(), ec301, "Division B",
                "MONDAY", null, "09:30", "10:30", ec301.getFacultyName(), "ECE-201", "SCHEDULED", false, null);
        createTimetableSlot("TT-EC-WED-1", college, stu2.getCourse(), stu2.getSemester(), ec302, "Division B",
                "WEDNESDAY", null, "11:00", "12:00", ec302.getFacultyName(), "ECE-Lab-1", "SCHEDULED", false, null);
        createTimetableSlot("TT-EC-SAT-1", college, stu2.getCourse(), stu2.getSemester(), ec301, "Division B",
                "SATURDAY", null, "09:30", "10:30", ec301.getFacultyName(), "ECE-201", "SCHEDULED", false, null);

        // Exams & Results for stu1
        Exam exOsFinal = createExam("EXM-CS501-FIN", college, stu1.getCourse(), stu1.getSemester(), cs501,
                "Operating Systems End-Semester Exam", "FINAL", "UPCOMING", today.plusDays(14),
                "10:00", "13:00", "Main Examination Hall A",
                "Carry college ID card and hall ticket. Non-programmable calculators only.", 100, 40, true);
        Exam exDbmsMid = createExam("EXM-CS502-MID", college, stu1.getCourse(), stu1.getSemester(), cs502,
                "DBMS Mid-Term Assessment", "MID_TERM", "COMPLETED", today.minusDays(25),
                "10:00", "12:00", "Block B - Hall 204",
                "Closed book written assessment.", 50, 20, false);
        Exam exCnMid = createExam("EXM-CS503-MID", college, stu1.getCourse(), stu1.getSemester(), cs503,
                "Computer Networks Mid-Term Assessment", "MID_TERM", "COMPLETED", today.minusDays(22),
                "10:00", "12:00", "Block B - Hall 205",
                "Closed book written assessment.", 50, 20, false);
        Exam exSeFinal = createExam("EXM-CS504-FIN", college, stu1.getCourse(), stu1.getSemester(), cs504,
                "Software Engineering Practical Viva", "PRACTICAL", "UPCOMING", today.plusDays(9),
                "14:00", "17:00", "CSE Project Lab 1",
                "Bring signed project SRS documentation.", 50, 20, true);

        ExamConfirmation conf = new ExamConfirmation();
        conf.setExam(exSeFinal);
        conf.setStudent(stu1);
        conf.setConfirmed(true);
        conf.setSeatNumber("CS-501-LAB1");
        conf.setConfirmedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        examConfirmationRepository.save(conf);

        createResult("RES-STU1-CS502", college, stu1, stu1.getSemester(), cs502, exDbmsMid,
                "Mid-Term Autumn 2026", "MID_TERM", 50, 20, 44, "A+", true, "Excellent ER modeling and SQL tuning.");
        createResult("RES-STU1-CS503", college, stu1, stu1.getSemester(), cs503, exCnMid,
                "Mid-Term Autumn 2026", "MID_TERM", 50, 20, 39, "A", true, "Strong grasp of TCP/IP routing.");

        // Exam & Result for stu2
        Exam exEcMid = createExam("EXM-EC301-MID", college, stu2.getCourse(), stu2.getSemester(), ec301,
                "Digital Signal Processing Mid-Term", "MID_TERM", "COMPLETED", today.minusDays(20),
                "09:30", "11:30", "ECE Hall 101", "Bring scientific calculator.", 50, 20, false);
        createExam("EXM-EC302-FIN", college, stu2.getCourse(), stu2.getSemester(), ec302,
                "Analog Circuits End-Semester Exam", "FINAL", "UPCOMING", today.plusDays(16),
                "10:00", "13:00", "ECE Block Auditorium", "Carry valid student ID.", 100, 40, true);
        createResult("RES-STU2-EC301", college, stu2, stu2.getSemester(), ec301, exEcMid,
                "Mid-Term Autumn 2026", "MID_TERM", 50, 20, 34, "B+", true, "Good work on FFT derivations.");

        // Sample PDF files on local storage
        String noticeKey = "notices/exam-timetable-2026.pdf";
        long noticeSize = fileStorageService.writeSamplePdfIfMissing(
                noticeKey,
                "End-Semester Examination Guidelines 2026",
                "Teach Us Institute of Technology - Controller of Examinations",
                List.of(
                        "1. Students must confirm exam registration at least 7 days prior.",
                        "2. Carry college ID card and hall ticket to the exam venue.",
                        "3. Minimum 75% attendance is required for final hall ticket eligibility."
                )
        );

        String osPdfKey = "materials/cs501-os-deadlocks.pdf";
        long osPdfSize = fileStorageService.writeSamplePdfIfMissing(
                osPdfKey,
                "CS501 Operating Systems - Deadlocks & Memory Paging",
                "Prepared by Dr. Kavita Rao",
                List.of(
                        "Unit 3: Deadlock prevention, avoidance (Banker's Algorithm), and recovery.",
                        "Unit 4: Virtual memory, demand paging, and page replacement algorithms.",
                        "Includes solved numerical exercises for end-semester preparation."
                )
        );

        String dbmsPdfKey = "materials/cs502-dbms-indexing.pdf";
        long dbmsPdfSize = fileStorageService.writeSamplePdfIfMissing(
                dbmsPdfKey,
                "CS502 DBMS - B+ Trees & Query Optimization",
                "Prepared by Prof. Nikhil Joshi",
                List.of(
                        "Module 4: Multi-level indexing, B+ tree insertion and deletion.",
                        "Module 5: Cost-based query optimization and join execution plans."
                )
        );

        String dspPdfKey = "materials/ec301-dsp-fft.pdf";
        long dspPdfSize = fileStorageService.writeSamplePdfIfMissing(
                dspPdfKey,
                "EC301 Digital Signal Processing - FFT Notes",
                "Prepared by Dr. Suresh Menon",
                List.of(
                        "Radix-2 Decimation-In-Time and Decimation-In-Frequency FFT.",
                        "Butterfly diagrams and computational complexity comparison."
                )
        );

        // Notices
        Notice nCollege = createNotice("NTC-CLG-001", college, null, null, null, null,
                "End-Semester Examination Schedule Published",
                "The final examination timetable and hall guidelines are now published. Please review your exam dates and confirm seating.",
                "EXAMINATION", "Controller of Examinations", Instant.now().minus(2, ChronoUnit.HOURS),
                "Exam_Guidelines_2026.pdf", "PDF", noticeSize, noticeKey);
        createNotice("NTC-CSE-002", college, stu1.getDepartment(), stu1.getCourse(), stu1.getSemester(), "Division A",
                "Operating Systems Lab Evaluation Rubric",
                "CSE Semester 5 Division A lab submissions must be uploaded before Friday 5:00 PM.",
                "CLASS", "Dr. Kavita Rao", Instant.now().minus(1, ChronoUnit.DAYS),
                null, null, 0L, null);
        createNotice("NTC-CLG-003", college, null, null, null, null,
                "Annual Technical Symposium Registrations Open",
                "Students across all departments are invited to submit project abstracts for Teach Us TechFest 2026.",
                "EVENT", "Dean of Student Affairs", Instant.now().minus(3, ChronoUnit.DAYS),
                null, null, 0L, null);
        createNotice("NTC-ECE-004", college, stu2.getDepartment(), stu2.getCourse(), stu2.getSemester(), null,
                "ECE Attendance Review Reminder",
                "Students below 75% attendance must meet their faculty advisor before the mid-semester review.",
                "DEPARTMENT", "Head of ECE Department", Instant.now().minus(12, ChronoUnit.HOURS),
                null, null, 0L, null);

        // Study Materials
        createStudyMaterial("MAT-CS501-01", college, stu1.getCourse(), stu1.getSemester(), cs501,
                "Deadlocks & Virtual Memory Complete Notes",
                "Comprehensive lecture notes covering Banker's algorithm, paging, and thrashing.",
                cs501.getFacultyName(), today.minusDays(5),
                "CS501_Deadlocks_Paging.pdf", "PDF", osPdfSize, osPdfKey);
        createStudyMaterial("MAT-CS502-02", college, stu1.getCourse(), stu1.getSemester(), cs502,
                "B+ Tree Indexing & Query Optimization Guide",
                "Annotated slides and SQL tuning examples for Semester 5 DBMS.",
                cs502.getFacultyName(), today.minusDays(3),
                "CS502_Indexing_Optimization.pdf", "PDF", dbmsPdfSize, dbmsPdfKey);
        createStudyMaterial("MAT-EC301-01", college, stu2.getCourse(), stu2.getSemester(), ec301,
                "FFT & Z-Transform Problem Set",
                "Worked examples for Radix-2 FFT butterfly stages.",
                ec301.getFacultyName(), today.minusDays(4),
                "EC301_FFT_Notes.pdf", "PDF", dspPdfSize, dspPdfKey);

        // Notifications for student1, parent1, student2, parent2
        createNotification("NTF-STU1-01", college, stu1.getUser(),
                "Exam Confirmation Required",
                "Confirm your seat for " + exOsFinal.getTitle() + " before the deadline.",
                "EXAM", false, "EXAMS", exOsFinal.getPublicId());
        createNotification("NTF-STU1-02", college, stu1.getUser(),
                "New Study Material Uploaded",
                "Prof. Nikhil Joshi uploaded B+ Tree Indexing & Query Optimization Guide.",
                "MATERIAL", false, "NOTES", "MAT-CS502-02");

        userRepository.findByIdentifier("parent1").ifPresent(parent1 -> {
            createNotification("NTF-PAR1-01", college, parent1,
                    "Mid-Term Result Published for Aarav Sharma",
                    "Results for DBMS and Computer Networks mid-term exams are now available.",
                    "EXAM", false, "RESULTS", stu1.getUser().getPublicId());
            createNotification("NTF-PAR1-02", college, parent1,
                    "College Notice: " + nCollege.getTitle(),
                    nCollege.getDescription(),
                    "NOTICE", false, "NOTICES", nCollege.getPublicId());
        });

        createNotification("NTF-STU2-01", college, stu2.getUser(),
                "Attendance Shortage Warning",
                "Your current attendance is below the 75.0% college threshold. Please attend upcoming lectures.",
                "ATTENDANCE", false, "ATTENDANCE", stu2.getUser().getPublicId());

        userRepository.findByIdentifier("parent2").ifPresent(parent2 ->
                createNotification("NTF-PAR2-01", college, parent2,
                        "Ward Attendance Alert: Diya Verma",
                        "Diya Verma's attendance is below 75.0%. Review subject-wise breakdown in the Attendance tab.",
                        "ATTENDANCE", false, "ATTENDANCE", stu2.getUser().getPublicId()));

        log.info("Seeded Phase 3 academic subjects, attendance, timetable, exams, results, notices, materials, and notifications.");
    }

    private Subject createSubject(String publicId, College college, Department dept, Course course, Semester sem,
                                  String code, String name, String facultyName, int credits) {
        Subject s = new Subject();
        s.setPublicId(publicId);
        s.setCollege(college);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setSemester(sem);
        s.setCode(code);
        s.setName(name);
        s.setFacultyName(facultyName);
        s.setCredits(credits);
        return subjectRepository.save(s);
    }

    private void enroll(Student student, Subject subject) {
        StudentSubjectEnrollment e = new StudentSubjectEnrollment();
        e.setStudent(student);
        e.setSubject(subject);
        e.setActive(true);
        enrollmentRepository.save(e);
    }

    private void seedAttendance(College college, Student student, Subject subject, LocalDate date,
                                String start, String end, String topic, String status, String remarks) {
        AttendanceSession session = new AttendanceSession();
        session.setPublicId("SES-" + subject.getCode() + "-" + date + "-" + start.replace(":", ""));
        session.setCollege(college);
        session.setSubject(subject);
        session.setSemester(student.getSemester());
        session.setClassDivision(student.getClassDivision());
        session.setSessionDate(date);
        session.setStartTime(start);
        session.setEndTime(end);
        session.setFacultyName(subject.getFacultyName());
        session.setTopic(topic);
        session.setCancelled(false);
        session = attendanceSessionRepository.save(session);

        AttendanceRecord rec = new AttendanceRecord();
        rec.setPublicId("REC-" + student.getRollNumber() + "-" + session.getId());
        rec.setCollege(college);
        rec.setSession(session);
        rec.setStudent(student);
        rec.setStatus(status);
        rec.setRemarks(remarks);
        attendanceRecordRepository.save(rec);
    }

    private void createTimetableSlot(String publicId, College college, Course course, Semester sem, Subject subject,
                                     String division, String dayOfWeek, LocalDate slotDate, String start, String end,
                                     String faculty, String classroom, String status, boolean isChanged, String note) {
        TimetableSlot slot = new TimetableSlot();
        slot.setPublicId(publicId);
        slot.setCollege(college);
        slot.setCourse(course);
        slot.setSemester(sem);
        slot.setSubject(subject);
        slot.setClassDivision(division);
        slot.setDayOfWeek(dayOfWeek);
        slot.setSlotDate(slotDate);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setFacultyName(faculty);
        slot.setClassroom(classroom);
        slot.setStatus(status);
        slot.setChanged(isChanged);
        slot.setChangeAlertNote(note);
        timetableSlotRepository.save(slot);
    }

    private Exam createExam(String publicId, College college, Course course, Semester sem, Subject subject,
                            String title, String examType, String status, LocalDate date, String start, String end,
                            String venue, String instructions, int maxMarks, int passingMarks, boolean requiresConfirmation) {
        Exam e = new Exam();
        e.setPublicId(publicId);
        e.setCollege(college);
        e.setCourse(course);
        e.setSemester(sem);
        e.setSubject(subject);
        e.setTitle(title);
        e.setExamType(examType);
        e.setStatus(status);
        e.setExamDate(date);
        e.setStartTime(start);
        e.setEndTime(end);
        e.setVenue(venue);
        e.setInstructions(instructions);
        e.setMaxMarks(maxMarks);
        e.setPassingMarks(passingMarks);
        e.setRequiresConfirmation(requiresConfirmation);
        return examRepository.save(e);
    }

    private void createResult(String publicId, College college, Student student, Semester sem, Subject subject,
                              Exam exam, String sessionName, String examType, int maxMarks, int passingMarks,
                              int obtainedMarks, String grade, boolean passed, String remarks) {
        ExamResult r = new ExamResult();
        r.setPublicId(publicId);
        r.setCollege(college);
        r.setStudent(student);
        r.setSemester(sem);
        r.setSubject(subject);
        r.setExam(exam);
        r.setExamSessionName(sessionName);
        r.setExamType(examType);
        r.setMaxMarks(maxMarks);
        r.setPassingMarks(passingMarks);
        r.setObtainedMarks(obtainedMarks);
        r.setGrade(grade);
        r.setPassed(passed);
        r.setRemarks(remarks);
        r.setPublishedAt(Instant.now().minus(10, ChronoUnit.DAYS));
        examResultRepository.save(r);
    }

    private Notice createNotice(String publicId, College college, Department dept, Course course, Semester sem,
                                String division, String title, String description, String category, String authority,
                                Instant publishedAt, String attName, String attType, long attSize, String attKey) {
        Notice n = new Notice();
        n.setPublicId(publicId);
        n.setCollege(college);
        n.setDepartment(dept);
        n.setCourse(course);
        n.setSemester(sem);
        n.setClassDivision(division);
        n.setTitle(title);
        n.setDescription(description);
        n.setCategory(category);
        n.setPublishingAuthority(authority);
        n.setPublishedAt(publishedAt);
        n.setAttachmentName(attName);
        n.setAttachmentType(attType);
        n.setAttachmentSizeBytes(attSize);
        n.setAttachmentStorageKey(attKey);
        return noticeRepository.save(n);
    }

    private void createStudyMaterial(String publicId, College college, Course course, Semester sem, Subject subject,
                                     String title, String description, String facultyName, LocalDate uploadedDate,
                                     String fileName, String fileType, long fileSize, String storageKey) {
        StudyMaterial m = new StudyMaterial();
        m.setPublicId(publicId);
        m.setCollege(college);
        m.setCourse(course);
        m.setSemester(sem);
        m.setSubject(subject);
        m.setTitle(title);
        m.setDescription(description);
        m.setFacultyName(facultyName);
        m.setUploadedDate(uploadedDate);
        m.setFileName(fileName);
        m.setFileType(fileType);
        m.setFileSizeBytes(fileSize);
        m.setStorageKey(storageKey);
        m.setActive(true);
        studyMaterialRepository.save(m);
    }

    private void createNotification(String publicId, College college, User recipient, String title, String message,
                                    String type, boolean read, String targetScreen, String targetId) {
        Notification n = new Notification();
        n.setPublicId(publicId);
        n.setCollege(college);
        n.setRecipientUser(recipient);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRead(read);
        n.setTargetScreen(targetScreen);
        n.setTargetId(targetId);
        n.setFcmDispatched(false);
        notificationRepository.save(n);
    }
}
