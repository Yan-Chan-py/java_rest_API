package ua.university.sms.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.StudentStatus;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    boolean existsByEmail(String email);

    Page<Student> findByStatus(StudentStatus status, Pageable pageable);

    Page<Student> findByAcademicYearStart(Integer academicYearStart, Pageable pageable);

    Page<Student> findByStatusAndAcademicYearStart(
            StudentStatus status, Integer academicYearStart, Pageable pageable);

    @Query(
            """
            SELECT DISTINCT s FROM Student s LEFT JOIN FETCH s.enrollments e LEFT JOIN FETCH e.course
            WHERE s.id = :id
            """)
    Optional<Student> findDetailedById(@Param("id") Long id);

    @Query(
            """
            SELECT DISTINCT s FROM Student s WHERE
              LOWER(CONCAT(s.lastName, ' ', s.firstName, ' ', COALESCE(s.middleName, ''))) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(s.email) LIKE LOWER(CONCAT('%', :q, '%'))
            """)
    Page<Student> searchByText(@Param("q") String fragment, Pageable pageable);

    @Query(
            """
            SELECT DISTINCT s FROM Student s JOIN s.enrollments e WHERE e.paid = false
            """)
    Page<Student> findWithUnpaidCourse(Pageable pageable);
}
