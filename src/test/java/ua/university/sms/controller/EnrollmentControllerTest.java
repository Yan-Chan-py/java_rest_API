package ua.university.sms.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ua.university.sms.exception.ResourceNotFoundException;
import ua.university.sms.model.dto.EnrollmentCreateRequest;
import ua.university.sms.model.dto.EnrollmentPatchRequest;
import ua.university.sms.model.dto.EnrollmentResponse;
import ua.university.sms.service.EnrollmentService;

@WebMvcTest(EnrollmentController.class)
class EnrollmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @Test
    void getById_whenEnrollmentExists_returnsOk() throws Exception {
        EnrollmentResponse response = EnrollmentResponse.builder()
                .id(1L)
                .studentId(2L)
                .courseId(3L)
                .courseCode("CS101")
                .courseTitle("Intro to CS")
                .academicYear(2023)
                .semester(1)
                .paid(true)
                .grade(95.0)
                .build();
        when(enrollmentService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/enrollments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.studentId").value(2L))
                .andExpect(jsonPath("$.courseCode").value("CS101"))
                .andExpect(jsonPath("$.grade").value(95.0))
                .andExpect(jsonPath("$.paid").value(true));
    }

    @Test
    void getById_whenEnrollmentDoesNotExist_returnsNotFound() throws Exception {
        when(enrollmentService.getById(99L)).thenThrow(new ResourceNotFoundException("Enrollment not found: id=99"));

        mockMvc.perform(get("/api/enrollments/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Enrollment not found: id=99"));
    }

    @Test
    void create_withValidBody_returnsCreated() throws Exception {
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(2L, 3L, 2023, 1);
        EnrollmentResponse response = EnrollmentResponse.builder()
                .id(10L)
                .studentId(2L)
                .courseId(3L)
                .academicYear(2023)
                .semester(1)
                .paid(false)
                .build();
        when(enrollmentService.create(any(EnrollmentCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.studentId").value(2L))
                .andExpect(jsonPath("$.paid").value(false));
    }

    @Test
    void create_withInvalidBody_returnsBadRequest() throws Exception {
        // Missing fields/invalid values
        EnrollmentCreateRequest request = new EnrollmentCreateRequest(null, 3L, 2023, 3); // Semester must be between 1 and 2

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void patch_withValidBody_returnsOk() throws Exception {
        EnrollmentPatchRequest request = new EnrollmentPatchRequest(88.0, true);
        EnrollmentResponse response = EnrollmentResponse.builder()
                .id(1L)
                .grade(88.0)
                .paid(true)
                .build();
        when(enrollmentService.patch(eq(1L), any(EnrollmentPatchRequest.class))).thenReturn(response);

        mockMvc.perform(patch("/api/enrollments/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.grade").value(88.0))
                .andExpect(jsonPath("$.paid").value(true));
    }

    @Test
    void delete_returnsNoContent() throws Exception {
        doNothing().when(enrollmentService).delete(1L);

        mockMvc.perform(delete("/api/enrollments/1"))
                .andExpect(status().isNoContent());
    }
}
