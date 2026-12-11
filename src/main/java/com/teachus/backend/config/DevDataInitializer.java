package com.teachus.backend.config;

import com.teachus.backend.entity.*;
import com.teachus.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Slf4j
@Component
@Order(1)
@Profile({"dev", "prod"})
@ConditionalOnProperty(name = "teachus.dev.seed-enabled", havingValue = "true")
@RequiredArgsConstructor
public class DevDataInitializer implements ApplicationRunner {

    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final StudentParentMappingRepository mappingRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${teachus.dev.seed-password:}")
    private String seedPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (seedPassword == null || seedPassword.isBlank()) {
            log.info("Skipping initial seed because seed password env var is empty.");
            return;
        }
        if (environment.acceptsProfiles(Profiles.of("prod")) && seedPassword.trim().length() < 12) {
            log.warn("Skipping initial seed in prod profile because BOOTSTRAP_SEED_PASSWORD must be at least 12 characters.");
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Initial users already exist ({}). Skipping seed cleanly without duplication.", userRepository.count());
            return;
        }

        College college = new College();
        college.setCode("CLG-01");
        college.setName("Teach Us Institute of Technology");
        college.setTimezone("Asia/Kolkata");
        college.setDateFormat("dd MMM yyyy");
        college.setTimeFormat("hh:mm a");
        college.setMinAttendancePercentage(new BigDecimal("75.00"));
        college.setActive(true);
        college = collegeRepository.save(college);

        Department cse = new Department();
        cse.setCollege(college);
        cse.setCode("CSE");
        cse.setName("Computer Science and Engineering");
        cse = departmentRepository.save(cse);

        Department ece = new Department();
        ece.setCollege(college);
        ece.setCode("ECE");
        ece.setName("Electronics and Communication");
        ece = departmentRepository.save(ece);

        Course btechCse = new Course();
        btechCse.setCollege(college);
        btechCse.setDepartment(cse);
        btechCse.setCode("BTECH-CSE");
        btechCse.setName("B.Tech Computer Science");
        btechCse.setDurationYears(4);
        btechCse = courseRepository.save(btechCse);

        Course btechEce = new Course();
        btechEce.setCollege(college);
        btechEce.setDepartment(ece);
        btechEce.setCode("BTECH-ECE");
        btechEce.setName("B.Tech Electronics");
        btechEce.setDurationYears(4);
        btechEce = courseRepository.save(btechEce);

        AcademicYear ay = new AcademicYear();
        ay.setCollege(college);
        ay.setLabel("2025-2026");
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay.setCurrentYear(true);
        ay = academicYearRepository.save(ay);

        Semester sem5 = new Semester();
        sem5.setCourse(btechCse);
        sem5.setAcademicYear(ay);
        sem5.setSemesterNumber(5);
        sem5.setLabel("Semester 5");
        sem5.setCurrentSemester(true);
        sem5 = semesterRepository.save(sem5);

        Semester sem3 = new Semester();
        sem3.setCourse(btechEce);
        sem3.setAcademicYear(ay);
        sem3.setSemesterNumber(3);
        sem3.setLabel("Semester 3");
        sem3.setCurrentSemester(true);
        sem3 = semesterRepository.save(sem3);

        Role studentRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parentRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();
        Role facultyRole = roleRepository.findByName(Role.RoleName.FACULTY).orElseThrow();
        Role adminRole = roleRepository.findByName(Role.RoleName.ADMIN).orElseThrow();

        String encoded = passwordEncoder.encode(seedPassword);

        User stu1User = createUser("USR-STU-1001", college, studentRole, "student1", "student1@teachus.edu", "Aarav Sharma", "+91-9876500001", encoded);
        Student stu1 = createStudent(stu1User, college, cse, btechCse, ay, sem5, "TU2025CSE001", "CS-501", "Division A", "Rajesh Sharma", "+91-9876500011", "Father", new BigDecimal("86.50"));

        User stu2User = createUser("USR-STU-1002", college, studentRole, "student2", "student2@teachus.edu", "Diya Verma", "+91-9876500002", encoded);
        Student stu2 = createStudent(stu2User, college, ece, btechEce, ay, sem3, "TU2025ECE002", "EC-302", "Division B", "Meera Verma", "+91-9876500012", "Mother", new BigDecimal("71.25"));

        User par1User = createUser("USR-PAR-2001", college, parentRole, "parent1", "parent1@teachus.edu", "Rajesh Sharma", "+91-9876500011", encoded);
        Parent par1 = createParent(par1User, college, "Father", "Civil Engineer");

        User par2User = createUser("USR-PAR-2002", college, parentRole, "parent2", "parent2@teachus.edu", "Meera Verma", "+91-9876500012", encoded);
        Parent par2 = createParent(par2User, college, "Mother", "Architect");

        link(stu1, par1, "Father", true);
        link(stu2, par2, "Mother", true);

        createUser("USR-FAC-3001", college, facultyRole, "faculty1", "faculty1@teachus.edu", "Dr. Kavita Rao", "+91-9876500031", encoded);
        createUser("USR-ADM-4001", college, adminRole, "admin1", "admin1@teachus.edu", "College Administrator", "+91-9876500041", encoded);

        log.info("Seeded development college, student, parent, ward mappings, faculty, and admin accounts.");
    }

    private User createUser(String publicId, College college, Role role, String username, String email, String displayName, String phone, String passwordHash) {
        User u = new User();
        u.setPublicId(publicId);
        u.setCollege(college);
        u.setRole(role);
        u.setUsername(username);
        u.setEmail(email);
        u.setDisplayName(displayName);
        u.setPhone(phone);
        u.setPasswordHash(passwordHash);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Student createStudent(User user, College college, Department dept, Course course, AcademicYear ay, Semester sem,
                                  String enrollment, String roll, String division, String gName, String gPhone, String gRel, BigDecimal attPct) {
        Student s = new Student();
        s.setUser(user);
        s.setCollege(college);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setAcademicYear(ay);
        s.setSemester(sem);
        s.setEnrollmentNumber(enrollment);
        s.setRollNumber(roll);
        s.setClassDivision(division);
        s.setAddress("Hostel Block B, Campus Road");
        s.setDateOfBirth("2005-04-12");
        s.setBloodGroup("O+");
        s.setGuardianName(gName);
        s.setGuardianPhone(gPhone);
        s.setGuardianRelation(gRel);
        s.setCanEditContactDetails(true);
        s.setAttendancePercentage(attPct);
        return studentRepository.save(s);
    }

    private Parent createParent(User user, College college, String relation, String occupation) {
        Parent p = new Parent();
        p.setUser(user);
        p.setCollege(college);
        p.setRelationLabel(relation);
        p.setOccupation(occupation);
        p.setAddress("42 Park Avenue, Pune");
        return parentRepository.save(p);
    }

    private void link(Student student, Parent parent, String relationship, boolean primary) {
        StudentParentMapping m = new StudentParentMapping();
        m.setStudent(student);
        m.setParent(parent);
        m.setRelationship(relationship);
        m.setPrimaryContact(primary);
        m.setActive(true);
        mappingRepository.save(m);
    }
}