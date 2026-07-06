package ua.university.sms.service;

import java.util.Objects;
import ua.university.sms.model.dto.CourseResponse;
import ua.university.sms.model.dto.EnrollmentResponse;
import ua.university.sms.model.dto.StudentResponse;
import ua.university.sms.model.dto.TeacherResponse;
import ua.university.sms.model.dto.TeacherSummaryDto;
import ua.university.sms.model.dto.TranscriptRowDto;
import ua.university.sms.model.entity.Course;
import ua.university.sms.model.entity.Enrollment;
import ua.university.sms.model.entity.Student;
import ua.university.sms.model.entity.Teacher;

final class DtoConverters {

    private DtoConverters() {}

    static String studentFullName(Student s) {
        String middle = Objects.toString(s.getMiddleName(), "").trim();
        return s.getLastName()
                + " "
                + s.getFirstName()
                + (middle.isEmpty() ? "" : " " + middle);
    }

    static String teacherFullName(Teacher t) {
        String middle = Objects.toString(t.getMiddleName(), "").trim();
        return t.getLastName()
                + " "
                + t.getFirstName()
                + (middle.isEmpty() ? "" : " " + middle);
    }

    static TeacherSummaryDto teacherSummary(Teacher t) {
        return TeacherSummaryDto.builder()
                .id(t.getId())
                .fullName(teacherFullName(t))
                .email(t.getEmail())
                .department(t.getDepartment())
                .build();
    }

    static TeacherResponse toTeacherResponse(Teacher t) {
        return TeacherResponse.builder()
                .id(t.getId())
                .firstName(t.getFirstName())
                .lastName(t.getLastName())
                .middleName(t.getMiddleName())
                .email(t.getEmail())
                .department(t.getDepartment())
                .build();
    }

    static StudentResponse toStudentResponse(Student s, Double weightedGpaOrNull) {
        return StudentResponse.builder()
                .id(s.getId())
                .lastName(s.getLastName())
                .firstName(s.getFirstName())
                .middleName(s.getMiddleName())
                .email(s.getEmail())
                .status(s.getStatus())
                .academicYearStart(s.getAcademicYearStart())
                .weightedGradeAverage(weightedGpaOrNull)
                .build();
    }

    static CourseResponse toCourseResponse(Course c) {
        return CourseResponse.builder()
                .id(c.getId())
                .code(c.getCode())
                .title(c.getTitle())
                .credits(c.getCredits())
                .teacher(DtoConverters.teacherSummary(c.getTeacher()))
                .build();
    }

    static EnrollmentResponse toEnrollmentResponse(Enrollment e) {
        return EnrollmentResponse.builder()
                .id(e.getId())
                .studentId(e.getStudent().getId())
                .courseId(e.getCourse().getId())
                .courseCode(e.getCourse().getCode())
                .courseTitle(e.getCourse().getTitle())
                .academicYear(e.getAcademicYear())
                .semester(e.getSemester())
                .grade(e.getGrade())
                .paid(e.isPaid())
                .build();
    }

    static TranscriptRowDto toRow(Enrollment e) {
        return TranscriptRowDto.builder()
                .courseCode(e.getCourse().getCode())
                .courseTitle(e.getCourse().getTitle())
                .credits(e.getCourse().getCredits())
                .academicYear(e.getAcademicYear())
                .semester(e.getSemester())
                .grade(e.getGrade())
                .paid(e.isPaid())
                .build();
    }
}
