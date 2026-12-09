package skyware.product.skywareapi.superadmin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import skyware.product.error.ValidationError;
import skyware.product.skywareapi.company.repository.CompanyRepository;
import skyware.product.skywareapi.student.repository.StudentRepository;
import skyware.product.skywareapi.teacher.repository.TeacherRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Provides weekly, monthly, and yearly registration graph analytics
 * across students, teachers, and companies.
 */
@Service
@RequiredArgsConstructor
public class RegistrationAnalyticsService {

    private static final DateTimeFormatter WEEKLY_LABEL_FORMAT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final CompanyRepository companyRepository;

    /**
     * Returns registration graph data for the requested period ("weekly", "monthly", "yearly", or "all").
     */
    public Map<String, Object> getRegistrationGraph(String type, Integer year) {
        String period = (type == null || type.trim().isEmpty()) ? "all" : type.trim().toLowerCase(Locale.ENGLISH);

        return switch (period) {
            case "weekly" -> getWeeklyGraph();
            case "monthly" -> getMonthlyGraph(year);
            case "yearly" -> getYearlyGraph();
            case "all" -> getAllGraphs(year);
            default -> throw new ValidationError("Invalid type '" + type + "'. Allowed values: weekly, monthly, yearly, all");
        };
    }

    /**
     * Returns day-by-day registration counts for the last 7 days (including today).
     */
    public Map<String, Object> getWeeklyGraph() {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        List<LocalDate> days = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            days.add(startDate.plusDays(i));
        }

        Map<LocalDate, Long> studentCounts = aggregateCounts(studentRepository.findCreatedAtBetween(start, end), LocalDateTime::toLocalDate);
        Map<LocalDate, Long> teacherCounts = aggregateCounts(teacherRepository.findCreatedAtBetween(start, end), LocalDateTime::toLocalDate);
        Map<LocalDate, Long> companyCounts = aggregateCounts(companyRepository.findCreatedAtBetween(start, end), LocalDateTime::toLocalDate);

        return buildPeriodPayload(
                "weekly",
                null,
                days,
                d -> d.format(WEEKLY_LABEL_FORMAT),
                d -> {
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("date", d.toString());
                    extra.put("day", d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
                    return extra;
                },
                studentCounts,
                teacherCounts,
                companyCounts
        );
    }

    /**
     * Returns month-by-month registration counts (Jan-Dec) for the target year (defaults to current year).
     */
    public Map<String, Object> getMonthlyGraph(Integer year) {
        int targetYear = (year != null) ? year : LocalDate.now().getYear();
        if (targetYear < 1970 || targetYear > 2100) {
            throw new ValidationError("Invalid year: " + targetYear);
        }

        LocalDateTime start = LocalDate.of(targetYear, 1, 1).atStartOfDay();
        LocalDateTime end = LocalDate.of(targetYear + 1, 1, 1).atStartOfDay();

        List<Integer> months = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++) {
            months.add(m);
        }

        Map<Integer, Long> studentCounts = aggregateCounts(studentRepository.findCreatedAtBetween(start, end), LocalDateTime::getMonthValue);
        Map<Integer, Long> teacherCounts = aggregateCounts(teacherRepository.findCreatedAtBetween(start, end), LocalDateTime::getMonthValue);
        Map<Integer, Long> companyCounts = aggregateCounts(companyRepository.findCreatedAtBetween(start, end), LocalDateTime::getMonthValue);

        return buildPeriodPayload(
                "monthly",
                targetYear,
                months,
                m -> Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                m -> Collections.emptyMap(),
                studentCounts,
                teacherCounts,
                companyCounts
        );
    }

    /**
     * Returns year-by-year registration counts across all available years (at least the last 5 years).
     */
    public Map<String, Object> getYearlyGraph() {
        List<LocalDateTime> studentTimestamps = studentRepository.findAllCreatedAt();
        List<LocalDateTime> teacherTimestamps = teacherRepository.findAllCreatedAt();
        List<LocalDateTime> companyTimestamps = companyRepository.findAllCreatedAt();

        int currentYear = LocalDate.now().getYear();
        int minYear = currentYear - 4;
        for (List<LocalDateTime> list : List.of(studentTimestamps, teacherTimestamps, companyTimestamps)) {
            for (LocalDateTime ts : list) {
                if (ts != null && ts.getYear() < minYear) {
                    minYear = ts.getYear();
                }
            }
        }

        List<Integer> years = new ArrayList<>();
        for (int y = minYear; y <= currentYear; y++) {
            years.add(y);
        }

        Map<Integer, Long> studentCounts = aggregateCounts(studentTimestamps, LocalDateTime::getYear);
        Map<Integer, Long> teacherCounts = aggregateCounts(teacherTimestamps, LocalDateTime::getYear);
        Map<Integer, Long> companyCounts = aggregateCounts(companyTimestamps, LocalDateTime::getYear);

        return buildPeriodPayload(
                "yearly",
                null,
                years,
                String::valueOf,
                y -> Collections.emptyMap(),
                studentCounts,
                teacherCounts,
                companyCounts
        );
    }

    private Map<String, Object> getAllGraphs(Integer year) {
        Map<String, Object> combined = new LinkedHashMap<>();
        combined.put("weekly", getWeeklyGraph());
        combined.put("monthly", getMonthlyGraph(year));
        combined.put("yearly", getYearlyGraph());
        return combined;
    }

    private <K> Map<K, Long> aggregateCounts(List<LocalDateTime> timestamps, Function<LocalDateTime, K> keyExtractor) {
        if (timestamps == null || timestamps.isEmpty()) {
            return Collections.emptyMap();
        }
        return timestamps.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(keyExtractor, Collectors.counting()));
    }

    private <K> Map<String, Object> buildPeriodPayload(
            String period,
            Integer year,
            List<K> keys,
            Function<K, String> labelExtractor,
            Function<K, Map<String, Object>> extraFieldsExtractor,
            Map<K, Long> studentCounts,
            Map<K, Long> teacherCounts,
            Map<K, Long> companyCounts) {

        List<String> labels = new ArrayList<>(keys.size());
        List<Long> studentSeries = new ArrayList<>(keys.size());
        List<Long> teacherSeries = new ArrayList<>(keys.size());
        List<Long> companySeries = new ArrayList<>(keys.size());
        List<Map<String, Object>> points = new ArrayList<>(keys.size());

        long studentTotal = 0;
        long teacherTotal = 0;
        long companyTotal = 0;

        for (K key : keys) {
            String label = labelExtractor.apply(key);
            long students = studentCounts.getOrDefault(key, 0L);
            long teachers = teacherCounts.getOrDefault(key, 0L);
            long companies = companyCounts.getOrDefault(key, 0L);

            labels.add(label);
            studentSeries.add(students);
            teacherSeries.add(teachers);
            companySeries.add(companies);

            studentTotal += students;
            teacherTotal += teachers;
            companyTotal += companies;

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("label", label);
            point.putAll(extraFieldsExtractor.apply(key));
            point.put("students", students);
            point.put("teachers", teachers);
            point.put("companies", companies);
            points.add(point);
        }

        Map<String, List<Long>> series = new LinkedHashMap<>();
        series.put("students", studentSeries);
        series.put("teachers", teacherSeries);
        series.put("companies", companySeries);

        Map<String, Long> totals = new LinkedHashMap<>();
        totals.put("students", studentTotal);
        totals.put("teachers", teacherTotal);
        totals.put("companies", companyTotal);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("period", period);
        if (year != null) {
            result.put("year", year);
        }
        result.put("labels", labels);
        result.put("series", series);
        result.put("data", points);
        result.put("totals", totals);
        return result;
    }
}
