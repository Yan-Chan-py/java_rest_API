package ua.university.sms.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.nullValue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper mapper;

    private final AtomicLong counter = new AtomicLong(System.nanoTime());

    private long next() {
        return counter.incrementAndGet();
    }

    @Test
    void createsStudent_readsById_transcriptEmpty() throws Exception {
        long n = next();
        String json =
                """
                        {"lastName":"Smith","firstName":"Ann","middleName":"O.","email":"student%d@univ.test","status":"ACTIVE","academicYearStart":2023}
                        """.formatted(n);

        MvcResult create =
                mockMvc.perform(
                                post("/api/students")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(json))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.id").exists())
                        .andReturn();

        long id =
                mapper.readTree(create.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/students/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightedGradeAverage").value(nullValue()));

        JsonNode transcript =
                mapper.readTree(
                        mockMvc.perform(get("/api/students/{id}/transcript", id))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());

        assertThat(transcript.get("rows").isEmpty()).isTrue();
    }

    @Test
    void duplicateStudentEmail_returns400() throws Exception {
        String email = "dup" + next() + "@univ.test";
        String body =
                "{\"lastName\":\"A\",\"firstName\":\"B\",\"middleName\":\"\",\"email\":\"%s\",\"status\":\"ACTIVE\",\"academicYearStart\":2022}"
                        .formatted(email);

        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentNotFound_returns404() throws Exception {
        mockMvc.perform(get("/api/students/{id}", 912345678901L)).andExpect(status().isNotFound());
    }

    @Test
    void invalidStudentEmail_returns400() throws Exception {
        String body =
                """
                        {"lastName":"A","firstName":"B","email":"not-email","status":"ACTIVE","academicYearStart":2024}
                        """;
        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enrollmentFlow_reportsAndRanking() throws Exception {
        String slug = "t" + next();
        long tid = postTeacher(slug);
        long cid = postCourse(slug, tid);
        long sid = postStudent(slug);

        String safeSlug = slug.replace('-', '_');
        mockMvc.perform(get("/api/students/search").queryParam("q", "s" + safeSlug)).andExpect(status().isOk());

        long enrollId =
                mapper.readTree(
                                postEnrollment(sid, cid, 2024, 1)
                                        .andExpect(status().isCreated())
                                        .andReturn()
                                        .getResponse()
                                        .getContentAsString())
                        .get("id")
                        .asLong();

        mockMvc.perform(
                        patch("/api/enrollments/{id}", enrollId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"grade\":80.0,\"paid\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(80.0));

        mockMvc.perform(get("/api/reports/courses/{courseId}/average-grade", cid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageNumericalGrade").value(80.0));

        mockMvc.perform(get("/api/reports/terms/weighted-average-grade")
                        .queryParam("academicYear", "2024")
                        .queryParam("semester", "1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/reports/students/top-by-gpa").queryParam("limit", "10"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/with-unpaid-courses")).andExpect(status().isOk());
    }

    @Test
    void duplicateEnrollment_returns400() throws Exception {
        long tid = postTeacher(next() + "_d");
        long cid = postCourse(next() + "_d", tid);
        long sid = postStudent(next() + "_d");

        postEnrollment(sid, cid, 2023, 2).andExpect(status().isCreated());

        postEnrollment(sid, cid, 2023, 2).andExpect(status().isBadRequest());
    }

    @Test
    void filterCoursesByTeacherAndCredits() throws Exception {
        long n = next();
        long tid = postTeacher(next() + "_c");
        mockMvc.perform(
                        post("/api/courses")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                                {"code":"TST%d","title":"Filtering","credits":5,"teacherId":%d}
                                                """.formatted(n, tid)))
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/api/courses").queryParam("teacherId", Long.toString(tid)).queryParam("credits", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void filterStudentsByStatusAndYear() throws Exception {
        long n = next();
        String email = "filt" + n + "@univ.test";
        mockMvc.perform(
                        post("/api/students")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                                {"lastName":"F","firstName":"G","middleName":"","email":"%s","status":"GRADUATED","academicYearStart":2019}
                                                """
                                                .formatted(email)))
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/api/students").queryParam("status", "GRADUATED").queryParam("year", "2019"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isNotEmpty());
    }

    @Test
    void updateStudent_thenDelete() throws Exception {
        long n = next();
        String updatedEmail = "up" + n + "@univ.test";

        JsonNode root =
                mapper.readTree(
                        mockMvc.perform(
                                        post("/api/students")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"lastName":"U","firstName":"Z","middleName":"","email":"start%d@u.test","status":"ACTIVE","academicYearStart":2025}
                                                                """.formatted(n)))
                                                .andExpect(status().isCreated())
                                                .andReturn()
                                                .getResponse()
                                                .getContentAsString());
        long id = root.get("id").asLong();

        mockMvc.perform(
                        put("/api/students/{id}", id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                                {"lastName":"U","firstName":"ZZ","middleName":"","email":"%s","status":"ACADEMIC_LEAVE","academicYearStart":2025}
                                                """.formatted(updatedEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACADEMIC_LEAVE"));

        mockMvc.perform(delete("/api/students/{id}", id)).andExpect(status().isNoContent());
    }

    private ResultActions postEnrollment(Long studentPk, Long coursePk, int year, int semester) throws Exception {
        return mockMvc.perform(
                        post("/api/enrollments")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"studentId\":%d,\"courseId\":%d,\"academicYear\":%d,\"semester\":%d}"
                                                .formatted(studentPk, coursePk, year, semester)));
    }

    private long postTeacher(String saltKey) throws Exception {
        return mapper.readTree(
                        mockMvc.perform(
                                        post("/api/teachers")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"lastName":"T%s","firstName":"Fac","middleName":"","email":"t%s@test.edu","department":"CS"}
                                                                """.formatted(saltKey.replace('-', '_'), saltKey.replace('-', '_'))))
                                                .andExpect(status().isCreated())
                                                .andReturn()
                                                .getResponse()
                                                .getContentAsString())
                .get("id")
                .asLong();
    }

    private long postCourse(String saltKey, Long teacherPk) throws Exception {
        String safeSalt = saltKey.replace('-', '_');
        return mapper.readTree(
                        mockMvc.perform(
                                        post("/api/courses")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"code":"CRS%s","title":"Algorithms","credits":6,"teacherId":%d}
                                                                """.formatted(safeSalt, teacherPk)))
                                                .andExpect(status().isCreated())
                                                .andReturn()
                                                .getResponse()
                                                .getContentAsString())
                .get("id")
                .asLong();
    }

    private long postStudent(String saltKey) throws Exception {
        String safeSalt = saltKey.replace('-', '_');
        return mapper.readTree(
                        mockMvc.perform(
                                        post("/api/students")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"lastName":"S%s","firstName":"L","middleName":"","email":"s%s@test.edu","status":"ACTIVE","academicYearStart":2024}
                                                                """.formatted(safeSalt, safeSalt)))
                                                .andExpect(status().isCreated())
                                                .andReturn()
                                                .getResponse()
                                                .getContentAsString())
                .get("id")
                .asLong();
    }
}
