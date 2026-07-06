package ua.university.sms.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.university.sms.model.entity.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("""
            SELECT e FROM Enrollment e JOIN FETCH e.course c JOIN FETCH c.teacher JOIN FETCH e.student WHERE e.id = :id
            """)
    Optional<Enrollment> findDetail(@Param("id") Long id);

    @Query(
            """
            SELECT COUNT(e) > 0 FROM Enrollment e WHERE e.student.id = :studentId AND e.course.id = :courseId
            AND e.academicYear = :year AND e.semester = :semester
            """)
    boolean existsDuplicate(
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId,
            @Param("year") Integer year,
            @Param("semester") Integer semester);

    Optional<Enrollment> findByStudent_IdAndCourse_IdAndAcademicYearAndSemester(
            Long studentId, Long courseId, Integer academicYear, Integer semester);

    @Query(
            """
            SELECT e FROM Enrollment e JOIN FETCH e.course c WHERE c.id = :courseId
            AND e.grade IS NOT NULL
            """)
    List<Enrollment> findGradedByCourse(@Param("courseId") Long courseId);

    @Query(
            """
            SELECT e FROM Enrollment e JOIN FETCH e.course c
            WHERE e.academicYear = :year AND e.semester = :semester AND e.grade IS NOT NULL
            """)
    List<Enrollment> findGradedByTerm(
            @Param("year") Integer academicYear, @Param("semester") Integer semester);

    @Query(
            """
            SELECT e FROM Enrollment e JOIN FETCH e.course c JOIN FETCH e.student s WHERE e.grade IS NOT NULL
            """)
    List<Enrollment> findAllGradedWithDetails();
}
