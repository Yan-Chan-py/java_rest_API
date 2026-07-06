package ua.university.sms.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.university.sms.model.entity.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByCode(String code);

    Optional<Course> findByCode(String code);

    Page<Course> findByTeacher_Id(Long teacherId, Pageable pageable);

    Page<Course> findByCredits(Integer credits, Pageable pageable);

    Page<Course> findByTeacher_IdAndCredits(Long teacherId, Integer credits, Pageable pageable);

    @Query("SELECT DISTINCT c FROM Course c JOIN FETCH c.teacher WHERE c.id = :id")
    Optional<Course> findWithTeacher(@Param("id") Long id);
}
