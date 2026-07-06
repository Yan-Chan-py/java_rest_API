package ua.university.sms.service;

import java.util.List;
import java.util.Objects;
import ua.university.sms.model.entity.Enrollment;

final class GpaCalculator {

    private GpaCalculator() {}

    /** Credit-weighted mean of numerical grades on a subset of enrollments. */
    static double weightedGradeAverage(List<Enrollment> enrollments) {
        double sumGradeCredits = 0;
        long sumCredits = 0;
        for (Enrollment e : enrollments) {
            if (e.getGrade() == null || e.getCourse() == null || e.getCourse().getCredits() == null) {
                continue;
            }
            int c = Objects.requireNonNullElse(e.getCourse().getCredits(), 0);
            if (c <= 0) {
                continue;
            }
            sumGradeCredits += e.getGrade() * c;
            sumCredits += c;
        }
        if (sumCredits == 0) {
            return Double.NaN;
        }
        return sumGradeCredits / sumCredits;
    }

    /** Simple arithmetic mean when every row shares the same course weight factor. */
    static double simpleMeanGrade(List<Double> grades) {
        return grades.stream().filter(Objects::nonNull).mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
    }
}
