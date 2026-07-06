package ua.university.sms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.StudentRequest;
import ua.university.sms.model.dto.StudentResponse;
import ua.university.sms.model.dto.TranscriptDto;
import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.StudentStatus;
import ua.university.sms.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void getById_whenStudentExists_returnsResponse() {
        // Arrange
        Long studentId = 1L;
        Student student = Student.builder()
                .id(studentId)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@univ.test")
                .status(StudentStatus.ACTIVE)
                .academicYearStart(2023)
                .enrollments(new ArrayList<>())
                .build();

        when(studentRepository.findDetailedById(studentId)).thenReturn(Optional.of(student));

        // Act
        StudentResponse response = studentService.getById(studentId);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(studentId);
        assertThat(response.firstName()).isEqualTo("John");
        assertThat(response.email()).isEqualTo("john.doe@univ.test");
        assertThat(response.weightedGradeAverage()).isNull();
        verify(studentRepository, times(1)).findDetailedById(studentId);
    }

    @Test
    void getById_whenStudentDoesNotExist_throwsResourceNotFoundException() {
        // Arrange
        Long studentId = 1L;
        when(studentRepository.findDetailedById(studentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> studentService.getById(studentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Student not found: id=" + studentId);
    }

    @Test
    void create_whenEmailAlreadyExists_throwsIllegalStateException() {
        // Arrange
        StudentRequest request = new StudentRequest("Doe", "John", "", "john.doe@univ.test", StudentStatus.ACTIVE, 2023);
        when(studentRepository.existsByEmail(request.email())).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> studentService.create(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Student email already registered");
        verify(studentRepository, never()).save(any());
    }

    @Test
    void create_whenEmailIsUnique_savesAndReturnsResponse() {
        // Arrange
        StudentRequest request = new StudentRequest("Doe", "John", "", "john.doe@univ.test", StudentStatus.ACTIVE, 2023);
        Student savedStudent = Student.builder()
                .id(2L)
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .status(request.status())
                .academicYearStart(request.academicYearStart())
                .build();

        when(studentRepository.existsByEmail(request.email())).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenReturn(savedStudent);

        // Act
        StudentResponse response = studentService.create(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.firstName()).isEqualTo("John");
        verify(studentRepository, times(1)).save(any(Student.class));
    }

    @Test
    void delete_whenStudentExists_deletesIt() {
        // Arrange
        Long id = 1L;
        when(studentRepository.existsById(id)).thenReturn(true);

        // Act
        studentService.delete(id);

        // Assert
        verify(studentRepository, times(1)).existsById(id);
        verify(studentRepository, times(1)).deleteById(id);
    }

    @Test
    void delete_whenStudentDoesNotExist_throwsResourceNotFoundException() {
        // Arrange
        Long id = 1L;
        when(studentRepository.existsById(id)).thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> studentService.delete(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Student not found: id=" + id);
        verify(studentRepository, never()).deleteById(anyLong());
    }

    @Test
    void filter_withAllParams_callsFindByStatusAndAcademicYearStart() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        StudentStatus status = StudentStatus.ACTIVE;
        Integer year = 2023;
        List<Student> students = List.of(
                Student.builder().id(1L).firstName("A").lastName("B").email("a@b.com").status(status).academicYearStart(year).build()
        );
        Page<Student> page = new PageImpl<>(students, pageable, 1);

        when(studentRepository.findByStatusAndAcademicYearStart(status, year, pageable)).thenReturn(page);

        // Act
        Page<StudentResponse> result = studentService.filter(status, year, pageable);

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).firstName()).isEqualTo("A");
        verify(studentRepository).findByStatusAndAcademicYearStart(status, year, pageable);
    }

    @Test
    void transcript_calculatesGpaAndFiltersRows() {
        // Arrange
        Long studentId = 1L;
        Course course1 = Course.builder().id(10L).code("MATH101").credits(4).build();
        Course course2 = Course.builder().id(11L).code("PHYS101").credits(3).build();

        Enrollment e1 = Enrollment.builder()
                .id(100L)
                .academicYear(2023)
                .semester(1)
                .course(course1)
                .grade(90.0)
                .paid(true)
                .build();
        Enrollment e2 = Enrollment.builder()
                .id(101L)
                .academicYear(2023)
                .semester(1)
                .course(course2)
                .grade(80.0)
                .paid(true)
                .build();

        Student student = Student.builder()
                .id(studentId)
                .firstName("John")
                .lastName("Doe")
                .middleName("M.")
                .email("john.doe@univ.test")
                .enrollments(List.of(e1, e2))
                .build();

        e1.setStudent(student);
        e2.setStudent(student);

        when(studentRepository.findDetailedById(studentId)).thenReturn(Optional.of(student));

        // Act
        TranscriptDto transcript = studentService.transcript(studentId, 2023, 1);

        // Assert
        assertThat(transcript).isNotNull();
        assertThat(transcript.studentId()).isEqualTo(studentId);
        assertThat(transcript.studentFullName()).isEqualTo("Doe John M.");
        // Weighted GPA calculation: (90.0 * 4 + 80.0 * 3) / (4 + 3) = (360 + 240) / 7 = 600 / 7 ≈ 85.714
        assertThat(transcript.weightedGradeAverage()).isCloseTo(85.71, within(0.01));
        assertThat(transcript.rows()).hasSize(2);
        assertThat(transcript.rows().get(0).courseCode()).isEqualTo("MATH101");
        assertThat(transcript.rows().get(1).courseCode()).isEqualTo("PHYS101");
    }
}
