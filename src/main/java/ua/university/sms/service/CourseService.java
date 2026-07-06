package ua.university.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.CourseRequest;
import ua.university.sms.model.dto.CourseResponse;
import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Teacher;
import ua.university.sms.repository.CourseRepository;
import ua.university.sms.repository.TeacherRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;

    public Page<CourseResponse> filter(Long teacherId, Integer credits, Pageable pageable) {
        Page<Course> page;
        if (teacherId != null && credits != null) {
            page = courseRepository.findByTeacher_IdAndCredits(teacherId, credits, pageable);
        } else if (teacherId != null) {
            page = courseRepository.findByTeacher_Id(teacherId, pageable);
        } else if (credits != null) {
            page = courseRepository.findByCredits(credits, pageable);
        } else {
            page = courseRepository.findAll(pageable);
        }
        return page.map(this::resolveResponse);
    }

    /** Loads teacher for each row (possible N+1 on large pages). Acceptable for course scope. */
    private CourseResponse resolveResponse(Course c) {
        Course full =
                courseRepository
                        .findWithTeacher(c.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + c.getId()));
        return DtoConverters.toCourseResponse(full);
    }

    public CourseResponse getById(Long id) {
        Course c =
                courseRepository
                        .findWithTeacher(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + id));
        return DtoConverters.toCourseResponse(c);
    }

    @Transactional
    public CourseResponse create(CourseRequest dto) {
        if (courseRepository.existsByCode(dto.code())) {
            throw new IllegalStateException("Course code already exists: " + dto.code());
        }
        Teacher teacher =
                teacherRepository
                        .findById(dto.teacherId())
                        .orElseThrow(() -> new ResourceNotFoundException("Teacher not found: id=" + dto.teacherId()));
        Course c =
                Course.builder()
                        .code(dto.code())
                        .title(dto.title())
                        .credits(dto.credits())
                        .teacher(teacher)
                        .build();
        courseRepository.save(c);
        Course withTeacher =
                courseRepository
                        .findWithTeacher(c.getId())
                        .orElseThrow(IllegalStateException::new);
        return DtoConverters.toCourseResponse(withTeacher);
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest dto) {
        Course c =
                courseRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + id));
        if (!c.getCode().equalsIgnoreCase(dto.code()) && courseRepository.existsByCode(dto.code())) {
            throw new IllegalStateException("Course code already exists: " + dto.code());
        }
        Teacher teacher =
                teacherRepository
                        .findById(dto.teacherId())
                        .orElseThrow(() -> new ResourceNotFoundException("Teacher not found: id=" + dto.teacherId()));

        c.setCode(dto.code());
        c.setTitle(dto.title());
        c.setCredits(dto.credits());
        c.setTeacher(teacher);
        courseRepository.flush();

        Course withTeacher =
                courseRepository.findWithTeacher(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found: id=" + id));
        return DtoConverters.toCourseResponse(withTeacher);
    }

    @Transactional
    public void delete(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Course not found: id=" + id);
        }
        courseRepository.deleteById(id);
    }
}
