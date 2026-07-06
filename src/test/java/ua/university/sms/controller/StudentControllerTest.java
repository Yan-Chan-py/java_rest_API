package ua.university.sms.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.StudentRequest;
import ua.university.sms.model.dto.StudentResponse;
import ua.university.sms.model.dto.TranscriptDto;
import ua.university.sms.model.entity.StudentStatus;
import ua.university.sms.service.StudentService;

@WebMvcTest(StudentController.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentService studentService;

    @Test
    void getById_whenStudentExists_returnsOk() throws Exception {
        StudentResponse response = new StudentResponse(
                1L, "Doe", "John", "", "john.doe@univ.test", StudentStatus.ACTIVE, 2023, 85.0
        );
        when(studentService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.weightedGradeAverage").value(85.0));
    }

    @Test
    void getById_whenStudentDoesNotExist_returnsNotFound() throws Exception {
        when(studentService.getById(99L)).thenThrow(new ResourceNotFoundException("Student not found: id=99"));

        mockMvc.perform(get("/api/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Student not found: id=99"));
    }

    @Test
    void create_withValidBody_returnsCreated() throws Exception {
        StudentRequest request = new StudentRequest(
                "Smith", "Alice", "M.", "alice.smith@univ.test", StudentStatus.ACTIVE, 2024
        );
        StudentResponse response = new StudentResponse(
                2L, "Smith", "Alice", "M.", "alice.smith@univ.test", StudentStatus.ACTIVE, 2024, null
        );
        when(studentService.create(any(StudentRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice.smith@univ.test"));
    }

    @Test
    void create_withInvalidBody_returnsBadRequest() throws Exception {
        // Empty fields, invalid email
        StudentRequest request = new StudentRequest(
                "", "", "", "not-an-email", null, 2024
        );

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void update_withValidBody_returnsOk() throws Exception {
        StudentRequest request = new StudentRequest(
                "Smith", "Alice", "M.", "alice.smith@univ.test", StudentStatus.ACTIVE, 2024
        );
        StudentResponse response = new StudentResponse(
                2L, "Smith", "Alice", "M.", "alice.smith@univ.test", StudentStatus.ACTIVE, 2024, 88.0
        );
        when(studentService.update(eq(2L), any(StudentRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/students/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.weightedGradeAverage").value(88.0));
    }

    @Test
    void delete_returnsNoContent() throws Exception {
        doNothing().when(studentService).delete(1L);

        mockMvc.perform(delete("/api/students/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void list_returnsPagedList() throws Exception {
        StudentResponse response = new StudentResponse(
                1L, "Doe", "John", "", "john@univ.test", StudentStatus.ACTIVE, 2023, null
        );
        PageImpl<StudentResponse> page = new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1);
        when(studentService.filter(eq(StudentStatus.ACTIVE), eq(2023), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/students")
                        .param("status", "ACTIVE")
                        .param("year", "2023")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void transcript_returnsTranscript() throws Exception {
        TranscriptDto transcript = TranscriptDto.builder()
                .studentId(1L)
                .studentFullName("Doe John")
                .weightedGradeAverage(85.0)
                .rows(List.of())
                .build();
        when(studentService.transcript(eq(1L), eq(2023), eq(1))).thenReturn(transcript);

        mockMvc.perform(get("/api/students/1/transcript")
                        .param("academicYear", "2023")
                        .param("semester", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(1L))
                .andExpect(jsonPath("$.weightedGradeAverage").value(85.0));
    }
}
