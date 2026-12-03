package shared;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.jfree.chart.ChartFactory;
import org.jfree.data.category.DefaultCategoryDataset;

/** Manual smoke check for the prepared cohort and artifact exports. Run from the test classpath. */
public final class FoundationSmoke {
    private FoundationSmoke() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3 || (args.length == 3 && !args[2].equals("--overwrite"))) {
            throw new IllegalArgumentException("Usage: FoundationSmoke <project-root> <output-directory> [--overwrite]");
        }
        var cohort = CohortLoader.load(Path.of(args[0]));
        var counts = new TreeMap<String, Integer>();
        for (var instance : cohort.instances()) {
            String label = instance.stringValue(cohort.instances().classIndex());
            counts.merge(cohort.targetMapping().get(label), 1, Integer::sum);
        }

        var rows = new ArrayList<List<String>>();
        var plot = new DefaultCategoryDataset();
        counts.forEach((label, count) -> {
            rows.add(List.of(label, Integer.toString(count)));
            plot.addValue(count, "Patients", label);
        });
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        bundle.addTable("foundation_smoke", new CsvTable(List.of("class", "patients"), rows));
        var chart = ChartFactory.createBarChart("Any Readmission (full prepared cohort)", "Class", "Patients", plot);
        bundle.addFigure("foundation_smoke", chart, 720, 420);
        Path manifest = bundle.publish(Path.of(args[1]), "foundation_smoke_manifest", cohort,
                ArtifactBundle.Scope.fullCohort(cohort, null), args.length == 3);
        System.out.printf("Verified %,d prepared records x %d attributes. Manifest: %s%n",
                cohort.instances().numInstances(), cohort.instances().numAttributes(), manifest);
    }
}
