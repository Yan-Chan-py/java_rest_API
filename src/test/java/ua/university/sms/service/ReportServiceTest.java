package ua.university.sms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.GpaStatisticDto;
import ua.university.sms.model.dto.StudentRankingDto;
import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.repository.CourseRepository;
import ua.university.sms.repository.EnrollmentRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private ReportService reportService;

    @Test
    void meanGradeForCourse_whenCourseNotFound_throwsResourceNotFoundException() {
        // Arrange
        Long courseId = 1L;
        when(courseRepository.findById(courseId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> reportService.meanGradeForCourse(courseId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Course not found: id=" + courseId);
    }

    @Test
    void meanGradeForCourse_whenNoEnrollments_returnsEmptyStatistic() {
        // Arrange
        Long courseId = 1L;
        Course course = Course.builder().id(courseId).code("CS101").build();
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findGradedByCourse(courseId)).thenReturn(List.of());

        // Act
        GpaStatisticDto stats = reportService.meanGradeForCourse(courseId);

        // Assert
        assertThat(stats).isNotNull();
        assertThat(stats.gradedEnrollmentCount()).isEqualTo(0L);
        assertThat(stats.averageNumericalGrade()).isNull();
        assertThat(stats.description()).contains("No graded enrollments");
    }

    @Test
    void meanGradeForCourse_whenGradedEnrollmentsExist_returnsArithmeticMean() {
        // Arrange
        Long courseId = 1L;
        Course course = Course.builder().id(courseId).code("CS101").build();
        Enrollment e1 = Enrollment.builder().grade(90.0).build();
        Enrollment e2 = Enrollment.builder().grade(80.0).build();

        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findGradedByCourse(courseId)).thenReturn(List.of(e1, e2));

        // Act
        GpaStatisticDto stats = reportService.meanGradeForCourse(courseId);

        // Assert
        assertThat(stats).isNotNull();
        assertThat(stats.gradedEnrollmentCount()).isEqualTo(2L);
        assertThat(stats.averageNumericalGrade()).isEqualTo(85.0);
        assertThat(stats.description()).contains("Arithmetic mean grade");
    }

    @Test
    void pooledGpaForTerm_returnsWeightedAverageForSemester() {
        // Arrange
        Course c1 = Course.builder().credits(4).build();
        Course c2 = Course.builder().credits(3).build();

        Enrollment e1 = Enrollment.builder().course(c1).grade(90.0).build();
        Enrollment e2 = Enrollment.builder().course(c2).grade(80.0).build();

        when(enrollmentRepository.findGradedByTerm(2023, 1)).thenReturn(List.of(e1, e2));

        // Act
        GpaStatisticDto stats = reportService.pooledGpaForTerm(2023, 1);

        // Assert
        assertThat(stats).isNotNull();
        assertThat(stats.gradedEnrollmentCount()).isEqualTo(2L);
        // (90 * 4 + 80 * 3) / 7 = 600 / 7 ≈ 85.714
        assertThat(stats.averageNumericalGrade()).isCloseTo(85.71, within(0.01));
    }

    @Test
    void topStudentsByWeightedGpa_calculatesRanksCorrectly() {
        // Arrange
        Student s1 = Student.builder().id(101L).firstName("Alice").lastName("Smith").build();
        Student s2 = Student.builder().id(102L).firstName("Bob").lastName("Jones").build();

        Course c1 = Course.builder().credits(5).build();

        Enrollment e1 = Enrollment.builder().student(s1).course(c1).grade(95.0).build();
        Enrollment e2 = Enrollment.builder().student(s2).course(c1).grade(90.0).build();

        when(enrollmentRepository.findAllGradedWithDetails()).thenReturn(List.of(e1, e2));

        // Act
        List<StudentRankingDto> ranking = reportService.topStudentsByWeightedGpa(10);

        // Assert
        assertThat(ranking).hasSize(2);
        assertThat(ranking.get(0).rank()).isEqualTo(1);
        assertThat(ranking.get(0).studentId()).isEqualTo(101L);
        assertThat(ranking.get(0).studentFullName()).isEqualTo("Smith Alice");
        assertThat(ranking.get(0).weightedGradeAverage()).isEqualTo(95.0);

        assertThat(ranking.get(1).rank()).isEqualTo(2);
        assertThat(ranking.get(1).studentId()).isEqualTo(102L);
        assertThat(ranking.get(1).studentFullName()).isEqualTo("Jones Bob");
        assertThat(ranking.get(1).weightedGradeAverage()).isEqualTo(90.0);
    }
}
