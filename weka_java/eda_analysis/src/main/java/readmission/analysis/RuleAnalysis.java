package readmission.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import readmission.analysis.AnalysisData.Patient;
import readmission.shared.CsvTable;

import static readmission.analysis.AnalysisData.*;
import static readmission.analysis.OutcomeTable.*;

final class RuleAnalysis {
    private RuleAnalysis() {}

    // The conjunction is false when either condition is false, even if the other is unknown.
    enum Match {
        YES, NO, UNKNOWN;

        static Match of(boolean value) { return value ? YES : NO; }

        Match and(Match other) {
            if (this == NO || other == NO) {
                return NO;
            }
            return this == YES && other == YES ? YES : UNKNOWN;
        }
    }

    record RuleCount(int patients, int positives, int unknown) {
        double confidence() { return patients == 0 ? Double.NaN : (double) positives / patients; }
    }

    static CsvTable build(AnalysisData data) {
        var config = data.service.getAsJsonObject("combined_conditions");
        if (!"full_cohort_readmission_rate".equals(config.get("lift_reference").getAsString())) {
            throw new IllegalArgumentException("Rule lift requires the full cohort readmission rate.");
        }
        var rows = new ArrayList<Map<String, Object>>();
        for (var entry : config.getAsJsonArray("rules")) {
            var rule = entry.getAsJsonObject();
            String history = rule.get("history_condition").getAsString();
            String stay = rule.get("stay_group").getAsString();
            if (data.stayGroups.stream().noneMatch(interval -> interval.label().equals(stay))) {
                throw new IllegalArgumentException("Unknown rule stay group: " + stay);
            }
            Function<Patient, Match> a = switch (history) {
                case "prior_inpatient" -> p -> Double.isNaN(p.number(data.inpatient)) ? Match.UNKNOWN
                        : Match.of(p.number(data.inpatient) > 0);
                case "no_recorded_prior_visits" -> p -> UNKNOWN.equals(p.history()) ? Match.UNKNOWN
                        : Match.of(p.history().equals(data.noVisits()));
                default -> throw new IllegalArgumentException("Unknown rule history condition: " + history);
            };
            Function<Patient, Match> b = p -> MISSING.equals(p.stay()) ? Match.UNKNOWN : Match.of(p.stay().equals(stay));
            var counts = List.of(count(data, a), count(data, b), count(data, p -> a.apply(p).and(b.apply(p))));
            var labels = List.of("A", "B", "A_and_B");
            for (int index = 0; index < counts.size(); index++) {
                var count = counts.get(index);
                double confidence = 100 * count.confidence();
                double lift = data.totalPositive == 0 ? Double.NaN
                        : count.confidence() / ((double) data.totalPositive / data.patients.size());
                rows.add(fields("history_condition", history, "stay_group", stay, "condition", labels.get(index),
                        "matched_patients", count.patients(), "matched_readmissions", count.positives(),
                        "matched_no_recorded_readmission", count.patients() - count.positives(),
                        "unknown_condition_patients", count.unknown(), "cohort_size", data.patients.size(),
                        "cohort_readmissions", data.totalPositive, "coverage_percent", percent(count.patients(), data.patients.size()),
                        "support_percent", percent(count.positives(), data.patients.size()), "confidence_percent", confidence,
                        "lift", lift, "small_group", data.small(count.patients(), count.positives()),
                        "confidence_difference_vs_a_pp", index == 2 ? confidence - 100 * counts.get(0).confidence() : Double.NaN,
                        "confidence_difference_vs_b_pp", index == 2 ? confidence - 100 * counts.get(1).confidence() : Double.NaN));
            }
        }
        return csv(rows);
    }

    private static RuleCount count(AnalysisData data, Function<Patient, Match> condition) {
        int matched = 0;
        int positive = 0;
        int unknown = 0;
        for (Patient patient : data.patients) {
            switch (condition.apply(patient)) {
                case YES -> {
                    matched++;
                    positive += patient.positive() ? 1 : 0;
                }
                case UNKNOWN -> unknown++;
                case NO -> { }
            }
        }
        return new RuleCount(matched, positive, unknown);
    }
}
