package com.hacktrack;

import static org.assertj.core.api.Assertions.*;

import com.hacktrack.colleges.entity.*;
import com.hacktrack.colleges.repository.*;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.*;
import com.hacktrack.users.repository.*;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

// Flyway runs before test transactions. Use a dedicated PostgreSQL database.
@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:postgresql://.+/hacktrack_test")
@Transactional
class MemberOneRepositoryTests {

    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired StudentRepository students;
    @Autowired CollegeRepository colleges;
    @Autowired DepartmentRepository departments;
    @Autowired CollegeRepresentativeRepository representatives;
    @Autowired EntityManager em;

    @Test
    void studentAndRolesRoundTripWithCollegeScopedQueries() {
        College own = college();
        College other = college();
        Department department = department(own);
        Student student = student(own, department);
        students.saveAndFlush(student);
        String email = student.getUser().getEmail();
        em.clear();

        User user = users.findByEmail(email).orElseThrow();
        assertThat(user.isActive()).isTrue();
        assertThat(user.getRoles()).extracting(Role::getName).containsExactly("STUDENT");
        Student loaded = students.findByUserId(user.getId()).orElseThrow();
        assertThat(loaded.getDepartment().getId()).isEqualTo(department.getId());
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(loaded.getVerificationStatus()).isEqualTo(VerificationStatus.PENDING);
        var page = PageRequest.of(0, 10);
        assertThat(students.findByCollegeIdAndVerificationStatus(
                own.getId(), VerificationStatus.PENDING, page).getContent()).containsExactly(loaded);
        assertThat(students.findByCollegeIdAndVerificationStatus(
                other.getId(), VerificationStatus.PENDING, page).getContent()).isEmpty();
        assertThat(departments.findByIdAndCollegeId(department.getId(), other.getId())).isEmpty();
    }

    @Test
    void rejectsDepartmentFromAnotherCollege() {
        Student invalid = student(college(), department(college()));
        assertThatThrownBy(() -> students.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("fk_student_department_college");
    }

    @Test
    void onlyOnePrimaryRepresentativePerCollege() {
        College college = college();
        CollegeRepresentative first = representatives.saveAndFlush(primary(college));
        em.clear();
        assertThat(representatives.findByCollegeIdAndPrimaryTrue(college.getId()))
                .map(CollegeRepresentative::getId).contains(first.getId());
        CollegeRepresentative second = primary(college);
        assertThatThrownBy(() -> representatives.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("uq_primary_college_representative");
    }

    private User user(String role) {
        User user = new User();
        user.setFullName("Repository Test");
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPasswordHash(UUID.randomUUID().toString());
        user.getRoles().add(roles.findByName(role).orElseThrow());
        return users.save(user);
    }

    private College college() {
        College college = new College();
        college.setName("College " + UUID.randomUUID());
        return colleges.save(college);
    }

    private Department department(College college) {
        Department department = new Department();
        department.setCollege(college);
        department.setName("Engineering");
        return departments.save(department);
    }

    private Student student(College college, Department department) {
        Student student = new Student();
        student.setUser(user("STUDENT"));
        student.setCollege(college);
        student.setDepartment(department);
        student.setRollNumber("001");
        return student;
    }

    private CollegeRepresentative primary(College college) {
        CollegeRepresentative rep = new CollegeRepresentative();
        rep.setCollege(college);
        rep.setUser(user("COLLEGE_REPRESENTATIVE"));
        rep.setPrimary(true);
        return rep;
    }
}
