package ua.university.sms.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.Teacher;

@DataJpaTest
class EnrollmentRepositoryTest {

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Student student;
    private Course course;
    private Teacher teacher;

    @BeforeEach
    void setUp() {
        teacher = Teacher.builder()
                .firstName("Albert")
                .lastName("Einstein")
                .email("ae@univ.test")
                .department("Physics")
                .build();
        entityManager.persist(teacher);

        course = Course.builder()
                .code("PHYS101")
                .title("Relativity")
                .credits(5)
                .teacher(teacher)
                .build();
        entityManager.persist(course);

        student = Student.builder()
                .firstName("Richard")
                .lastName("Feynman")
                .email("rf@univ.test")
                .academicYearStart(2023)
                .build();
        entityManager.persist(student);

        entityManager.flush();
    }

    @Test
    void existsDuplicate_detectsDuplicatesCorrectly() {
        // Arrange
        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();
        entityManager.persist(enrollment);
        entityManager.flush();

        // Act & Assert
        boolean hasDuplicate = enrollmentRepository.existsDuplicate(
                student.getId(), course.getId(), 2023, 1
        );
        boolean noDuplicate = enrollmentRepository.existsDuplicate(
                student.getId(), course.getId(), 2023, 2
        );

        assertThat(hasDuplicate).isTrue();
        assertThat(noDuplicate).isFalse();
    }

    @Test
    void findDetail_fetchesAllRelations() {
        // Arrange
        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();
        entityManager.persist(enrollment);
        entityManager.flush();
        entityManager.clear();

        // Act
        Optional<Enrollment> foundOpt = enrollmentRepository.findDetail(enrollment.getId());

        // Assert
        assertThat(foundOpt).isPresent();
        Enrollment found = foundOpt.get();
        assertThat(found.getStudent().getFirstName()).isEqualTo("Richard");
        assertThat(found.getCourse().getTitle()).isEqualTo("Relativity");
        assertThat(found.getCourse().getTeacher().getLastName()).isEqualTo("Einstein");
    }

    @Test
    void findGradedByCourse_returnsOnlyGradedEnrollments() {
        // Arrange
        Student s2 = Student.builder()
                .firstName("Niels")
                .lastName("Bohr")
                .email("nb@univ.test")
                .academicYearStart(2023)
                .build();
        entityManager.persist(s2);

        Enrollment graded = Enrollment.builder()
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .grade(95.0)
                .paid(true)
                .build();
        Enrollment ungraded = Enrollment.builder()
                .student(s2)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .grade(null)
                .paid(true)
                .build();
        entityManager.persist(graded);
        entityManager.persist(ungraded);
        entityManager.flush();

        // Act
        List<Enrollment> gradedList = enrollmentRepository.findGradedByCourse(course.getId());

        // Assert
        assertThat(gradedList).hasSize(1);
        assertThat(gradedList.get(0).getGrade()).isEqualTo(95.0);
    }
}
