package ua.university.sms.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ua.university.sms.model.dto.StudentRequest;
import ua.university.sms.model.dto.StudentResponse;
import ua.university.sms.model.dto.TranscriptDto;
import ua.university.sms.model.entity.StudentStatus;
import ua.university.sms.service.StudentService;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@Validated
@Tag(name = "Students")
public class StudentController {

    private final StudentService studentService;

    @GetMapping
    @Operation(summary = "Paged list with filters by academic status and enrolment start year")
    public Page<StudentResponse> list(
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) Integer year,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return studentService.filter(status, year, pageable);
    }

    @GetMapping("/search")
    @Operation(summary = "Search student by substring in full name or email")
    public Page<StudentResponse> search(
            @RequestParam(name = "q") @NotBlank String query,
            @PageableDefault(size = 20, sort = {"lastName", "firstName"}, direction = Sort.Direction.ASC)
                    Pageable pageable) {
        return studentService.search(query.strip(), pageable);
    }

    @GetMapping("/with-unpaid-courses")
    @Operation(summary = "Students having at least one enrollment with paid=false")
    public Page<StudentResponse> unpaid(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return studentService.withUnpaidEnrollment(pageable);
    }

    @GetMapping("/{id}")
    public StudentResponse one(@PathVariable Long id) {
        return studentService.getById(id);
    }

    @GetMapping("/{id}/transcript")
    @Operation(summary = "Transcript filtered by academic year / semester when provided")
    public TranscriptDto transcript(
            @PathVariable Long id,
            @RequestParam(required = false) Integer academicYear,
            @RequestParam(required = false) Integer semester) {
        return studentService.transcript(id, academicYear, semester);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(@Valid @RequestBody StudentRequest dto) {
        return studentService.create(dto);
    }

    @PutMapping("/{id}")
    public StudentResponse replace(@PathVariable Long id, @Valid @RequestBody StudentRequest dto) {
        return studentService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        studentService.delete(id);
    }
}
