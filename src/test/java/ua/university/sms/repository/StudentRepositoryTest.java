package ua.university.sms.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.StudentStatus;
import ua.university.sms.model.entity.Teacher;

@DataJpaTest
class StudentRepositoryTest {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findDetailedById_returnsStudentWithLoadedEnrollmentsAndCourses() {
        // Arrange
        Teacher teacher = Teacher.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe.t@univ.test")
                .department("CS")
                .build();
        entityManager.persist(teacher);

        Course course = Course.builder()
                .code("MATH101")
                .title("Calculus")
                .credits(4)
                .teacher(teacher)
                .build();
        entityManager.persist(course);

        Student student = Student.builder()
                .firstName("Ann")
                .lastName("Smith")
                .email("ann.smith@univ.test")
                .status(StudentStatus.ACTIVE)
                .academicYearStart(2023)
                .build();
        entityManager.persist(student);

        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();
        entityManager.persist(enrollment);

        student.getEnrollments().add(enrollment);
        entityManager.flush();
        entityManager.clear(); // Clear cache to force database queries

        // Act
        Optional<Student> foundOpt = studentRepository.findDetailedById(student.getId());

        // Assert
        assertThat(foundOpt).isPresent();
        Student found = foundOpt.get();
        assertThat(found.getEnrollments()).hasSize(1);
        assertThat(found.getEnrollments().get(0).getCourse().getCode()).isEqualTo("MATH101");
    }

    @Test
    void searchByText_matchesNameOrEmailFragment() {
        // Arrange
        Student s1 = Student.builder()
                .firstName("Alexander")
                .lastName("Hamilton")
                .email("alex@univ.test")
                .academicYearStart(2023)
                .build();
        Student s2 = Student.builder()
                .firstName("Aaron")
                .lastName("Burr")
                .email("aaron.burr@univ.test")
                .academicYearStart(2023)
                .build();
        entityManager.persist(s1);
        entityManager.persist(s2);
        entityManager.flush();

        // Act
        Page<Student> alexSearch = studentRepository.searchByText("alex", PageRequest.of(0, 10));
        Page<Student> burrSearch = studentRepository.searchByText("Burr", PageRequest.of(0, 10));

        // Assert
        assertThat(alexSearch.getContent()).hasSize(1);
        assertThat(alexSearch.getContent().get(0).getLastName()).isEqualTo("Hamilton");

        assertThat(burrSearch.getContent()).hasSize(1);
        assertThat(burrSearch.getContent().get(0).getFirstName()).isEqualTo("Aaron");
    }

    @Test
    void findWithUnpaidCourse_returnsOnlyStudentsWithUnpaidCourses() {
        // Arrange
        Teacher teacher = Teacher.builder()
                .firstName("John")
                .lastName("Doe")
                .email("teacher@univ.test")
                .department("CS")
                .build();
        entityManager.persist(teacher);

        Course course = Course.builder()
                .code("CS101")
                .title("Intro")
                .credits(3)
                .teacher(teacher)
                .build();
        entityManager.persist(course);

        Student s1 = Student.builder()
                .firstName("Paid")
                .lastName("Student")
                .email("paid@univ.test")
                .academicYearStart(2023)
                .build();
        Student s2 = Student.builder()
                .firstName("Unpaid")
                .lastName("Student")
                .email("unpaid@univ.test")
                .academicYearStart(2023)
                .build();
        entityManager.persist(s1);
        entityManager.persist(s2);

        Enrollment e1 = Enrollment.builder()
                .student(s1)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(true)
                .build();
        Enrollment e2 = Enrollment.builder()
                .student(s2)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();
        entityManager.persist(e1);
        entityManager.persist(e2);

        entityManager.flush();
        entityManager.clear();

        // Act
        Page<Student> unpaidPage = studentRepository.findWithUnpaidCourse(PageRequest.of(0, 10));

        // Assert
        assertThat(unpaidPage.getContent()).hasSize(1);
        assertThat(unpaidPage.getContent().get(0).getFirstName()).isEqualTo("Unpaid");
    }
}
