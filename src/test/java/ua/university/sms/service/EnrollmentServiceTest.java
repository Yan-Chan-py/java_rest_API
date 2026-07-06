package ua.university.sms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.EnrollmentCreateRequest;
import ua.university.sms.model.dto.EnrollmentPatchRequest;
import ua.university.sms.model.dto.EnrollmentResponse;
import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.repository.CourseRepository;
import ua.university.sms.repository.EnrollmentRepository;
import ua.university.sms.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void getById_whenEnrollmentExists_returnsResponse() {
        // Arrange
        Long enrollmentId = 1L;
        Student student = Student.builder().id(2L).firstName("John").lastName("Doe").build();
        Course course = Course.builder().id(3L).code("CS101").title("Intro to CS").credits(5).build();
        Enrollment enrollment = Enrollment.builder()
                .id(enrollmentId)
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(true)
                .grade(95.0)
                .build();

        when(enrollmentRepository.findDetail(enrollmentId)).thenReturn(Optional.of(enrollment));

        // Act
        EnrollmentResponse response = enrollmentService.getById(enrollmentId);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(enrollmentId);
        assertThat(response.studentId()).isEqualTo(2L);
        assertThat(response.courseCode()).isEqualTo("CS101");
        assertThat(response.grade()).isEqualTo(95.0);
        assertThat(response.paid()).isTrue();
    }

    @Test
    void getById_whenEnrollmentDoesNotExist_throwsResourceNotFoundException() {
        // Arrange
        Long enrollmentId = 1L;
        when(enrollmentRepository.findDetail(enrollmentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> enrollmentService.getById(enrollmentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Enrollment not found: id=" + enrollmentId);
    }

    @Test
    void create_whenDuplicateExists_throwsIllegalStateException() {
        // Arrange
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(2L, 3L, 2023, 1);
        when(enrollmentRepository.existsDuplicate(2L, 3L, 2023, 1)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> enrollmentService.create(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate enrollment");
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void create_whenStudentNotFound_throwsResourceNotFoundException() {
        // Arrange
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(2L, 3L, 2023, 1);
        when(enrollmentRepository.existsDuplicate(2L, 3L, 2023, 1)).thenReturn(false);
        when(studentRepository.findById(2L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> enrollmentService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Student not found: id=2");
    }

    @Test
    void create_whenCourseNotFound_throwsResourceNotFoundException() {
        // Arrange
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(2L, 3L, 2023, 1);
        Student student = Student.builder().id(2L).build();
        when(enrollmentRepository.existsDuplicate(2L, 3L, 2023, 1)).thenReturn(false);
        when(studentRepository.findById(2L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(3L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> enrollmentService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Course not found: id=3");
    }

    @Test
    void create_whenValid_savesAndReturnsResponse() {
        // Arrange
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(2L, 3L, 2023, 1);
        Student student = Student.builder().id(2L).firstName("John").lastName("Doe").build();
        Course course = Course.builder().id(3L).code("CS101").title("Intro to CS").credits(5).build();
        Enrollment savedEnrollment = Enrollment.builder()
                .id(10L)
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();

        when(enrollmentRepository.existsDuplicate(2L, 3L, 2023, 1)).thenReturn(false);
        when(studentRepository.findById(2L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(3L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findDetail(any())).thenReturn(Optional.of(savedEnrollment));

        // Act
        EnrollmentResponse response = enrollmentService.create(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.studentId()).isEqualTo(2L);
        assertThat(response.courseId()).isEqualTo(3L);
        assertThat(response.paid()).isFalse();
        verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
    }

    @Test
    void patch_updatesGradeAndPaidStatus() {
        // Arrange
        Long enrollmentId = 1L;
        Student student = Student.builder().id(2L).build();
        Course course = Course.builder().id(3L).code("CS101").credits(5).build();
        Enrollment enrollment = Enrollment.builder()
                .id(enrollmentId)
                .student(student)
                .course(course)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .grade(null)
                .build();

        EnrollmentPatchRequest patchRequest = new EnrollmentPatchRequest(85.5, true);

        when(enrollmentRepository.findDetail(enrollmentId)).thenReturn(Optional.of(enrollment));

        // Act
        EnrollmentResponse response = enrollmentService.patch(enrollmentId, patchRequest);

        // Assert
        assertThat(enrollment.getGrade()).isEqualTo(85.5);
        assertThat(enrollment.isPaid()).isTrue();
        verify(enrollmentRepository, times(1)).flush();
    }

    @Test
    void delete_whenExists_deletesIt() {
        // Arrange
        Long id = 1L;
        when(enrollmentRepository.existsById(id)).thenReturn(true);

        // Act
        enrollmentService.delete(id);

        // Assert
        verify(enrollmentRepository).existsById(id);
        verify(enrollmentRepository).deleteById(id);
    }

    @Test
    void delete_whenDoesNotExist_throwsResourceNotFoundException() {
        // Arrange
        Long id = 1L;
        when(enrollmentRepository.existsById(id)).thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> enrollmentService.delete(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Enrollment not found: id=" + id);
        verify(enrollmentRepository, never()).deleteById(anyLong());
    }
}
