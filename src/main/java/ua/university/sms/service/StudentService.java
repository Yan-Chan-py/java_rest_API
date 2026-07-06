package ua.university.sms.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.StudentRequest;
import ua.university.sms.model.dto.StudentResponse;
import ua.university.sms.model.dto.TranscriptDto;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.StudentStatus;
import ua.university.sms.repository.StudentRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;

    private static Double weightedAverageOrNull(Student s) {
        double avg = GpaCalculator.weightedGradeAverage(s.getEnrollments());
        return Double.isNaN(avg) ? null : avg;
    }

    public Page<StudentResponse> filter(StudentStatus status, Integer academicYearStart, Pageable pageable) {
        Page<Student> page;
        if (status != null && academicYearStart != null) {
            page = studentRepository.findByStatusAndAcademicYearStart(status, academicYearStart, pageable);
        } else if (status != null) {
            page = studentRepository.findByStatus(status, pageable);
        } else if (academicYearStart != null) {
            page = studentRepository.findByAcademicYearStart(academicYearStart, pageable);
        } else {
            page = studentRepository.findAll(pageable);
        }
        return page.map(s -> DtoConverters.toStudentResponse(s, null));
    }

    public Page<StudentResponse> search(String fragment, Pageable pageable) {
        return studentRepository
                .searchByText(fragment, pageable)
                .map(s -> DtoConverters.toStudentResponse(s, null));
    }

    public Page<StudentResponse> withUnpaidEnrollment(Pageable pageable) {
        return studentRepository.findWithUnpaidCourse(pageable).map(s -> DtoConverters.toStudentResponse(s, null));
    }

    public StudentResponse getById(Long id) {
        Student s = studentRepository
                .findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: id=" + id));
        return DtoConverters.toStudentResponse(s, weightedAverageOrNull(s));
    }

    public TranscriptDto transcript(Long studentId, Integer academicYear, Integer semester) {
        Student s = studentRepository
                .findDetailedById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: id=" + studentId));
        List<Enrollment> rows =
                s.getEnrollments().stream()
                        .filter(
                                e -> academicYear == null || Objects.equals(e.getAcademicYear(), academicYear))
                        .filter(e -> semester == null || Objects.equals(e.getSemester(), semester))
                        .sorted(
                                Comparator.comparing(Enrollment::getAcademicYear)
                                        .thenComparing(Enrollment::getSemester)
                                        .thenComparing(en -> en.getCourse().getCode()))
                        .toList();
        var dtos =
                rows.stream().map(DtoConverters::toRow).toList();
        return TranscriptDto.builder()
                .studentId(s.getId())
                .studentFullName(DtoConverters.studentFullName(s))
                .weightedGradeAverage(
                        weightedAverageOrNullStudentSubset(s.getEnrollments(), academicYear, semester))
                .rows(new ArrayList<>(dtos))
                .build();
    }

    /** Weighted GPA on enrollments satisfying optional filters; all enrollments if both null */
    private static Double weightedAverageOrNullStudentSubset(
            List<Enrollment> all, Integer academicYear, Integer semester) {
        List<Enrollment> filtered =
                all.stream()
                        .filter(
                                e ->
                                        academicYear == null
                                                || Objects.equals(e.getAcademicYear(), academicYear))
                        .filter(e -> semester == null || Objects.equals(e.getSemester(), semester))
                        .toList();
        double avg = GpaCalculator.weightedGradeAverage(filtered);
        return Double.isNaN(avg) ? null : avg;
    }

    @Transactional
    public StudentResponse create(StudentRequest dto) {
        if (studentRepository.existsByEmail(dto.email())) {
            throw new IllegalStateException("Student email already registered: " + dto.email());
        }
        Student s =
                Student.builder()
                        .lastName(dto.lastName())
                        .firstName(dto.firstName())
                        .middleName(dto.middleName())
                        .email(dto.email())
                        .status(dto.status())
                        .academicYearStart(dto.academicYearStart())
                        .build();
        s = studentRepository.save(s);
        return DtoConverters.toStudentResponse(s, null);
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest dto) {
        Student s =
                studentRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Student not found: id=" + id));
        if (!s.getEmail().equalsIgnoreCase(dto.email())) {
            if (studentRepository.existsByEmail(dto.email())) {
                throw new IllegalStateException("Student email already registered: " + dto.email());
            }
        }
        s.setLastName(dto.lastName());
        s.setFirstName(dto.firstName());
        s.setMiddleName(dto.middleName());
        s.setEmail(dto.email());
        s.setStatus(dto.status());
        s.setAcademicYearStart(dto.academicYearStart());
        studentRepository.flush();
        Student detailed =
                studentRepository
                        .findDetailedById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Student not found: id=" + id));
        return DtoConverters.toStudentResponse(detailed, weightedAverageOrNull(detailed));
    }

    @Transactional
    public void delete(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Student not found: id=" + id);
        }
        studentRepository.deleteById(id);
    }
}
