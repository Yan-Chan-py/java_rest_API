package ua.university.sms.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.GpaStatisticDto;
import ua.university.sms.model.dto.StudentRankingDto;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.repository.CourseRepository;
import ua.university.sms.repository.EnrollmentRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;

    public List<StudentRankingDto> topStudentsByWeightedGpa(int limit) {
        if (limit < 1) {
            limit = 1;
        }
        List<Enrollment> graded = enrollmentRepository.findAllGradedWithDetails();
        var byStudent =
                graded.stream().collect(java.util.stream.Collectors.groupingBy(e -> e.getStudent().getId()));
        record Pair(Long sid, Student st, Double gpa) {}

        List<Pair> ranking =
                byStudent.entrySet().stream()
                        .map(
                                e -> {
                                    Student student =
                                            e.getValue().stream().map(Enrollment::getStudent).findFirst().orElseThrow();
                                    double g = GpaCalculator.weightedGradeAverage(e.getValue());
                                    return new Pair(student.getId(), student, Double.isNaN(g) ? -1.0 : g);
                                })
                        .filter(p -> p.gpa >= 0)
                        .sorted(Comparator.<Pair>comparingDouble(Pair::gpa).reversed().thenComparing(Pair::sid))
                        .limit(limit)
                        .toList();

        List<StudentRankingDto> out = new ArrayList<>();
        int rank = 1;
        for (Pair p : ranking) {
            out.add(
                    StudentRankingDto.builder()
                            .rank(rank++)
                            .studentId(p.sid())
                            .studentFullName(DtoConverters.studentFullName(p.st()))
                            .weightedGradeAverage(p.gpa())
                            .build());
        }
        return out;
    }

    public GpaStatisticDto pooledGpaForTerm(Integer academicYear, Integer semester) {
        Objects.requireNonNull(academicYear, "academicYear");
        Objects.requireNonNull(semester, "semester");
        List<Enrollment> graded = enrollmentRepository.findGradedByTerm(academicYear, semester);
        double avg = GpaCalculator.weightedGradeAverage(graded);
        long count = graded.stream().filter(en -> en.getGrade() != null && en.getCourse() != null).count();
        return GpaStatisticDto.builder()
                .gradedEnrollmentCount(count)
                .averageNumericalGrade(Double.isNaN(avg) ? null : avg)
                .description(
                        "Credit-weighted mean grade for all graded enrollments in academic year "
                                + academicYear
                                + ", semester "
                                + semester)
                .build();
    }

    public GpaStatisticDto meanGradeForCourse(Long courseId) {
        Objects.requireNonNull(courseId);
        courseRepository
                .findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + courseId));

        List<Enrollment> graded = enrollmentRepository.findGradedByCourse(courseId);
        if (graded.isEmpty()) {
            return GpaStatisticDto.builder()
                    .gradedEnrollmentCount(0L)
                    .averageNumericalGrade(null)
                    .description(
                            "No graded enrollments for course id=" + courseId + " (grades not yet submitted)")
                    .build();
        }
        double mean =
                GpaCalculator.simpleMeanGrade(graded.stream().map(Enrollment::getGrade).toList());
        return GpaStatisticDto.builder()
                .gradedEnrollmentCount((long) graded.size())
                .averageNumericalGrade(Double.isNaN(mean) ? null : mean)
                .description("Arithmetic mean grade on course id=" + courseId)
                .build();
    }
}
