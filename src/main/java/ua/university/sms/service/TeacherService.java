package ua.university.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.TeacherRequest;
import ua.university.sms.model.dto.TeacherResponse;
import ua.university.sms.model.entity.Teacher;
import ua.university.sms.repository.TeacherRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository teacherRepository;

    public Page<TeacherResponse> findAll(Pageable pageable) {
        return teacherRepository.findAll(pageable).map(DtoConverters::toTeacherResponse);
    }

    public TeacherResponse getById(Long id) {
        Teacher t =
                teacherRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Teacher not found: id=" + id));
        return DtoConverters.toTeacherResponse(t);
    }

    @Transactional
    public TeacherResponse create(TeacherRequest dto) {
        if (teacherRepository.existsByEmail(dto.email())) {
            throw new IllegalStateException("Teacher email already registered: " + dto.email());
        }
        Teacher t =
                Teacher.builder()
                        .lastName(dto.lastName())
                        .firstName(dto.firstName())
                        .middleName(dto.middleName())
                        .email(dto.email())
                        .department(dto.department())
                        .build();
        t = teacherRepository.save(t);
        return DtoConverters.toTeacherResponse(t);
    }

    @Transactional
    public TeacherResponse update(Long id, TeacherRequest dto) {
        Teacher t =
                teacherRepository
                        .findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Teacher not found: id=" + id));
        if (!t.getEmail().equalsIgnoreCase(dto.email())) {
            if (teacherRepository.existsByEmail(dto.email())) {
                throw new IllegalStateException("Teacher email already registered: " + dto.email());
            }
        }
        t.setLastName(dto.lastName());
        t.setFirstName(dto.firstName());
        t.setMiddleName(dto.middleName());
        t.setEmail(dto.email());
        t.setDepartment(dto.department());
        teacherRepository.flush();
        return DtoConverters.toTeacherResponse(t);
    }

    @Transactional
    public void delete(Long id) {
        if (!teacherRepository.existsById(id)) {
            throw new ResourceNotFoundException("Teacher not found: id=" + id);
        }
        teacherRepository.deleteById(id);
    }
}
