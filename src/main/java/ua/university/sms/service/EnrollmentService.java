package ua.university.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public EnrollmentResponse getById(Long id) {
        Enrollment e =
                enrollmentRepository
                        .findDetail(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: id=" + id));
        return DtoConverters.toEnrollmentResponse(e);
    }

    @Transactional
    public EnrollmentResponse create(EnrollmentCreateRequest dto) {
        if (enrollmentRepository.existsDuplicate(
                dto.studentId(), dto.courseId(), dto.academicYear(), dto.semester())) {
            throw new IllegalStateException(
                    "Duplicate enrollment for the same student, course, academic year and semester");
        }

        Student student =
                studentRepository
                        .findById(dto.studentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Student not found: id=" + dto.studentId()));

        Course course =
                courseRepository
                        .findById(dto.courseId())
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + dto.courseId()));

        Enrollment e =
                Enrollment.builder()
                        .student(student)
                        .course(course)
                        .academicYear(dto.academicYear())
                        .semester(dto.semester())
                        .paid(false)
                        .grade(null)
                        .build();
        enrollmentRepository.save(e);

        return DtoConverters.toEnrollmentResponse(
                enrollmentRepository
                        .findDetail(e.getId())
                        .orElseThrow(IllegalStateException::new));
    }

    @Transactional
    public EnrollmentResponse patch(Long id, EnrollmentPatchRequest patch) {
        Enrollment e =
                enrollmentRepository
                        .findDetail(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: id=" + id));
        if (patch.grade() != null) {
            e.setGrade(patch.grade());
        }
        if (patch.paid() != null) {
            e.setPaid(patch.paid());
        }
        enrollmentRepository.flush();
        return DtoConverters.toEnrollmentResponse(
                enrollmentRepository.findDetail(id).orElseThrow(IllegalStateException::new));
    }

    @Transactional
    public void delete(Long id) {
        if (!enrollmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Enrollment not found: id=" + id);
        }
        enrollmentRepository.deleteById(id);
    }
}
