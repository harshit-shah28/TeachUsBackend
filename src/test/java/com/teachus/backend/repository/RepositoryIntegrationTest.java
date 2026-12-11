package com.teachus.backend.repository;

import com.teachus.backend.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositoryIntegrationTest {

    @Autowired private RoleRepository roleRepository;
    @Autowired private CollegeRepository collegeRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private ParentRepository parentRepository;
    @Autowired private StudentParentMappingRepository mappingRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void flywaySeededAllFourRoles() {
        assertThat(roleRepository.findByName(Role.RoleName.STUDENT)).isPresent();
        assertThat(roleRepository.findByName(Role.RoleName.PARENT)).isPresent();
        assertThat(roleRepository.findByName(Role.RoleName.FACULTY)).isPresent();
        assertThat(roleRepository.findByName(Role.RoleName.ADMIN)).isPresent();
    }

    @Test
    void userFindByIdentifier_matchesUsernameOrEmailCaseInsensitively() {
        College college = saveCollege("CLG-REPO-1");
        Role role = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        User u = saveUser(college, role, "USR-REPO-1", "repoStudent", "RepoStudent@TeachUs.edu");

        assertThat(userRepository.findByIdentifier("REPOSTUDENT")).contains(u);
        assertThat(userRepository.findByIdentifier("repostudent@teachus.edu")).contains(u);
        assertThat(userRepository.findByIdentifier("nonexistent")).isEmpty();
    }

    @Test
    void uniqueConstraints_preventDuplicateUsername() {
        College college = saveCollege("CLG-REPO-2");
        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();

        saveUser(college, stuRole, "USR-DUP-1", "dupuser", "dup1@teachus.edu");
        User u2 = new User();
        u2.setPublicId("USR-DUP-2");
        u2.setCollege(college);
        u2.setRole(stuRole);
        u2.setUsername("dupuser");
        u2.setEmail("dup2@teachus.edu");
        u2.setDisplayName("Dup");
        u2.setPasswordHash("hash");
        u2.setActive(true);

        assertThatThrownBy(() -> userRepository.saveAndFlush(u2))
                .isInstanceOf(DataIntegrityViolationException.class);
        entityManager.clear();
    }

    @Test
    void studentParentMappingRepository_fetchesActiveLinkedWardByPublicId() {
        College college = saveCollege("CLG-REPO-3");
        Department dept = new Department();
        dept.setCollege(college);
        dept.setCode("CSE");
        dept.setName("CSE");
        dept = departmentRepository.save(dept);

        Course course = new Course();
        course.setCollege(college);
        course.setDepartment(dept);
        course.setCode("BTECH");
        course.setName("BTech");
        course.setDurationYears(4);
        course = courseRepository.save(course);

        AcademicYear ay = new AcademicYear();
        ay.setCollege(college);
        ay.setLabel("2025-26");
        ay.setStartDate(LocalDate.of(2025, 7, 1));
        ay.setEndDate(LocalDate.of(2026, 5, 31));
        ay = academicYearRepository.save(ay);

        Semester sem = new Semester();
        sem.setCourse(course);
        sem.setAcademicYear(ay);
        sem.setSemesterNumber(1);
        sem.setLabel("Sem 1");
        sem = semesterRepository.save(sem);

        Role stuRole = roleRepository.findByName(Role.RoleName.STUDENT).orElseThrow();
        Role parRole = roleRepository.findByName(Role.RoleName.PARENT).orElseThrow();

        User u1 = saveUser(college, stuRole, "USR-MAP-1", "mapstu", "mapstu@teachus.edu");
        Student s = new Student();
        s.setUser(u1);
        s.setCollege(college);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setAcademicYear(ay);
        s.setSemester(sem);
        s.setEnrollmentNumber("ENR-MAP-1");
        s.setRollNumber("R-MAP-1");
        s.setAttendancePercentage(new BigDecimal("85.00"));
        s = studentRepository.saveAndFlush(s);

        User pu = saveUser(college, parRole, "USR-PAR-MAP", "mappar", "mappar@teachus.edu");
        Parent p = new Parent();
        p.setUser(pu);
        p.setCollege(college);
        p.setRelationLabel("Father");
        p = parentRepository.saveAndFlush(p);

        StudentParentMapping m1 = new StudentParentMapping();
        m1.setStudent(s);
        m1.setParent(p);
        m1.setRelationship("Father");
        m1.setPrimaryContact(true);
        m1.setActive(true);
        mappingRepository.saveAndFlush(m1);

        assertThat(mappingRepository.findByParentIdAndStudentUserPublicIdAndActiveTrue(p.getId(), "USR-MAP-1")).isPresent();
    }

    private College saveCollege(String code) {
        College c = new College();
        c.setCode(code);
        c.setName("College " + code);
        c.setTimezone("Asia/Kolkata");
        c.setDateFormat("dd MMM yyyy");
        c.setTimeFormat("hh:mm a");
        c.setMinAttendancePercentage(new BigDecimal("75.00"));
        c.setActive(true);
        return collegeRepository.save(c);
    }

    private User saveUser(College college, Role role, String publicId, String username, String email) {
        User u = new User();
        u.setPublicId(publicId);
        u.setCollege(college);
        u.setRole(role);
        u.setUsername(username);
        u.setEmail(email);
        u.setDisplayName(username);
        u.setPasswordHash("hash");
        u.setActive(true);
        return userRepository.saveAndFlush(u);
    }
}