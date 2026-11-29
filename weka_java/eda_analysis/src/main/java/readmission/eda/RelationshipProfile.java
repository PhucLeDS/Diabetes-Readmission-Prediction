package readmission.eda;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import readmission.shared.CsvTable;
import readmission.shared.NumericSummary;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;
import weka.core.Instances;

import static readmission.eda.EdaValues.percent;

final class RelationshipProfile {
    static final List<String> STAY_SERVICES = List.of("num_lab_procedures", "num_procedures", "num_medications");
    private static final List<String> LABELS = List.of("NO", "<30", ">30");
    private static final List<String> CLASSES = List.of("not_readmitted", "readmitted");

    private RelationshipProfile() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        tables.put("stay_service_summary", stayServices(data.instances()));
        tables.put("age_prior_visits", ageVisits(data.prepared(), data.instances()));
        tables.put("outcome_distribution", outcomes(data));
    }

    private static CsvTable stayServices(Instances data) {
        var groups = new HashMap<Double, List<Integer>>();
        int stay = data.attribute("time_in_hospital").index();
        for (int index = 0; index < data.size(); index++) {
            groups.computeIfAbsent(data.get(index).value(stay), ignored -> new ArrayList<>()).add(index);
        }
        var table = new ProfileTable("time_in_hospital", "measure", "patients", "valid", "q1", "median", "q3");
        var ordered = groups.keySet().stream().sorted().toList();
        for (double days : ordered) {
            var members = groups.get(days);
            for (String service : STAY_SERVICES) {
                int field = data.attribute(service).index();
                var stats = NumericSummary.of(members.stream().mapToDouble(index -> data.get(index).value(field)));
                table.add(days, service, members.size(), stats.valid(), stats.quantile(0.25), stats.quantile(0.5),
                        stats.quantile(0.75));
            }
        }
        return table.csv();
    }

    private static CsvTable ageVisits(CsvTable cohort, Instances data) {
        var counts = new HashMap<String, int[][]>();
        int age = cohort.column("age");
        int[] columns = NumericProfile.priorVisitColumns(data);
        for (int index = 0; index < data.size(); index++) {
            String band = cohort.rows().get(index).get(age);
            var group = counts.computeIfAbsent(band, ignored -> new int[columns.length][3]);
            for (int field = 0; field < columns.length; field++) {
                double value = data.get(index).value(columns[field]);
                group[field][0]++;
                if (!Double.isNaN(value)) {
                    group[field][1]++;
                    if (value > 0) {
                        group[field][2]++;
                    }
                }
            }
        }
        var table = new ProfileTable("age", "service", "patients", "valid", "positive", "percent_of_age_group");
        for (String band : EdaValues.levels(counts.keySet(), EdaValues.AGE_BANDS, Comparator.naturalOrder())) {
            for (int field = 0; field < columns.length; field++) {
                int[] stats = counts.get(band)[field];
                table.add(band, EdaValues.PRIOR_VISITS.get(field), stats[0], stats[1], stats[2], percent(stats[2], stats[0]));
            }
        }
        return table.csv();
    }

    private static CsvTable outcomes(PreparedCohort data) {
        var cohort = data.prepared();
        var counts = EdaValues.counts(cohort.rows(), cohort.column("readmitted"));
        var mapped = new HashMap<String, Integer>();
        var table = new ProfileTable("representation", "label", "any_readmission_class", "patients", "cohort_size", "percent");
        int size = cohort.rows().size();
        for (String label : LABELS) {
            String target = data.targetMapping().get(label);
            int patients = counts.getOrDefault(label, 0);
            mapped.merge(target, patients, Integer::sum);
            table.add("Original", label, target, patients, size, percent(patients, size));
        }
        for (String label : CLASSES) {
            int patients = mapped.getOrDefault(label, 0);
            table.add("Any Readmission", label, label, patients, size, percent(patients, size));
        }
        return table.csv();
    }
}
