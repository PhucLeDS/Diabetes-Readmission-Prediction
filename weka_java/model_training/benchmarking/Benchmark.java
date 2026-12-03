package benchmarking;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.function.Supplier;

import weka.classifiers.Classifier;
import weka.classifiers.CostMatrix;
import weka.classifiers.Evaluation;
import weka.classifiers.bayes.NaiveBayes;
import weka.classifiers.functions.Logistic;
import weka.classifiers.meta.CostSensitiveClassifier;
import weka.classifiers.meta.FilteredClassifier;
import weka.classifiers.meta.LogitBoost;
import weka.classifiers.rules.ZeroR;
import weka.classifiers.trees.J48;
import weka.classifiers.trees.RandomForest;
import weka.classifiers.trees.RandomTree;
import weka.core.Instances;
import weka.core.converters.ConverterUtils.DataSource;
import weka.filters.Filter;
import weka.filters.MultiFilter;
import weka.filters.supervised.instance.ClassBalancer;
import weka.filters.unsupervised.attribute.NominalToBinary;
import weka.filters.unsupervised.attribute.ReplaceMissingValues;

/**
 * Accuracy-oriented benchmark of ZeroR and five models. For each model: setting by
 * Validation PR-AUC, cutoff by Validation accuracy (both from a Train fit), locked in outputs/benchmark.
 * The model with the highest Validation PR-AUC is marked selected. Training and 10-fold CV blocks use Train;
 * the Test block refits on Train + Validation, for all models. A rerun reuses the lock and checks every checksum;
 * delete that folder to select again.
 *
 * One self-contained file, no build step. From the repository root (JDK 21+, weka.jar):
 *   java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "C:\Program Files\Weka-3-9-6\weka.jar" weka_java\model_training\benchmarking\Benchmark.java
 * Optional arguments: train.arff validation.arff test.arff (default: the parent folder's E0 data).
 * The console output is also written to outputs/benchmark.log.
 * It does not write the outputs/model_training release files.
 * The model settings mirror model/Trainer.java and model/Encoder.java; keep them in step.
 * shortcut: the 10-fold CV is not grouped by patient; quote the Test block.
 */
public final class Benchmark {

    private static final Path OUT = Path.of("outputs", "benchmark");
    private static final String[] ORDER = {"ZeroR", "J48", "RandomForest", "NaiveBayes", "Logistic", "LogitBoost"};

    private static final String DEFAULT_PREFIX = "../data/processed/datasets_E0_E7/E0_D00/arff/E0_D00_";
    private static final int SEED = 42;

    /** One model setting: how to build it, and whether it needs one-hot encoding / class balancing. */
    record Candidate(String params, Supplier<Classifier> make, boolean oneHot, boolean balance) {}

    private Benchmark() {}

    private static Map<String, List<Candidate>> models() {
        var m = new LinkedHashMap<String, List<Candidate>>();
        var j48 = new ArrayList<Candidate>();
        for (int minObj : new int[]{50, 200, 500}) {
            j48.add(new Candidate("minNumObj=" + minObj + ";laplace",
                    () -> { J48 c = new J48(); c.setMinNumObj(minObj); c.setUseLaplace(true); return c; }, false, true));
        }
        m.put("J48", j48);
        var rf = new ArrayList<Candidate>();
        for (int minLeaf : new int[]{1, 25, 100}) {
            rf.add(new Candidate("trees=200;minLeaf=" + minLeaf, () -> {
                RandomForest c = new RandomForest();
                c.setNumIterations(200);
                ((RandomTree) c.getClassifier()).setMinNum(minLeaf);
                c.setSeed(SEED);
                c.setNumExecutionSlots(Runtime.getRuntime().availableProcessors());
                return c;
            }, false, true));
        }
        m.put("RandomForest", rf);
        var nb = new ArrayList<Candidate>();
        for (boolean disc : new boolean[]{false, true}) {
            nb.add(new Candidate("discretize=" + disc,
                    () -> { NaiveBayes c = new NaiveBayes(); c.setUseSupervisedDiscretization(disc); return c; }, false, false));
        }
        m.put("NaiveBayes", nb);
        var lr = new ArrayList<Candidate>();
        for (double ridge : new double[]{1e-8, 1.0, 100.0}) {
            lr.add(new Candidate("ridge=" + ridge,
                    () -> { Logistic c = new Logistic(); c.setRidge(ridge); return c; }, true, false));
        }
        m.put("Logistic", lr);
        var lb = new ArrayList<Candidate>();
        for (int iters : new int[]{100, 200, 500}) {
            lb.add(new Candidate("iterations=" + iters,
                    () -> { LogitBoost c = new LogitBoost(); c.setNumIterations(iters); c.setSeed(SEED); return c; }, false, false));
        }
        m.put("LogitBoost", lb);
        return m;
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) args = new String[]{DEFAULT_PREFIX + "train.arff", DEFAULT_PREFIX + "validation.arff", DEFAULT_PREFIX + "test.arff"};
        if (args.length != 3) throw new IllegalArgumentException("Usage: Benchmark [train.arff validation.arff test.arff]");
        for (String path : args) require(Files.exists(Path.of(path)), "Missing " + Path.of(path).toAbsolutePath() + " (run from the repository root)");
        Files.createDirectories(OUT);
        try (var log = Files.newOutputStream(Path.of("outputs", "benchmark.log"))) {
            PrintStream console = System.out;
            System.setOut(new PrintStream(new OutputStream() {
                @Override public void write(int b) throws IOException { console.write(b); log.write(b); }
                @Override public void write(byte[] b, int off, int len) throws IOException { console.write(b, off, len); log.write(b, off, len); }
                @Override public void flush() throws IOException { console.flush(); log.flush(); }
            }, true));
            try {
                benchmark(args);
            } finally {
                System.out.flush();
                System.setOut(console);
            }
        }
    }

    private static void benchmark(String[] args) throws Exception {
        Instances train = read(args[0]), val = read(args[1]), test = read(args[2]);
        int pos = train.classAttribute().indexOfValue("readmitted");
        if (pos < 0) throw new IllegalArgumentException("class has no value 'readmitted': " + train.classAttribute());

        if (!train.equalHeaders(val) || !train.equalHeaders(test)) throw new IllegalArgumentException("ARFF headers differ.");
        var trainVal = new Instances(train);
        trainVal.addAll(val);

        Path lockFile = OUT.resolve("lock.properties"), results = OUT.resolve("test_results.csv"),
                manifest = OUT.resolve("manifest.properties");
        var data = new Properties();
        String[] splits = {"train", "validation", "test"};
        for (int k = 0; k < 3; k++) data.setProperty("sha256." + splits[k], sha256(Path.of(args[k])));

        Properties lock, previous = null;
        if (Files.exists(lockFile)) {
            lock = load(lockFile);
            for (String key : data.stringPropertyNames()) require(data.getProperty(key).equals(lock.getProperty(key)),
                    "Data changed since the lock was written (" + key + "). Delete " + OUT + " to select again.");
            if (Files.exists(manifest)) {
                previous = load(manifest);
                require(sha256(lockFile).equals(previous.getProperty("sha256.lock")), "lock.properties was modified.");
                require(sha256(results).equals(previous.getProperty("sha256.results")), "test_results.csv was modified.");
            }
            System.out.println("Reusing verified lock: " + lockFile);
        } else {
            lock = select(train, val, pos);
            lock.putAll(data);
            store(lock, lockFile);
        }

        var summary = new ArrayList<String>();
        var csv = new ArrayList<String>();
        summary.add(String.format("%-13s %-24s %6s %8s %6s %6s %6s %6s %s", "model", "setting", "cutoff", "test_acc", "roc", "pr", "prec", "recall", "selected"));
        csv.add("model,setting,cutoff,validation_pr_auc,test_accuracy,test_roc_auc,test_pr_auc,test_precision,test_recall,selected");
        for (String name : ORDER) {
            String setting = lock.getProperty(name + ".setting");
            Supplier<Classifier> plain = ZeroR::new;
            if (!name.equals("ZeroR")) {
                Candidate chosen = models().get(name).stream().filter(c -> c.params().equals(setting)).findFirst()
                        .orElseThrow(() -> new IllegalStateException("Locked setting no longer exists: " + name + " " + setting));
                plain = () -> untrained(chosen);
            }
            double t = Double.parseDouble(lock.getProperty(name + ".cutoff"));
            Evaluation[] on = report(name, plain, t, train, trainVal, test, pos);
            boolean selected = name.equals(lock.getProperty("selected"));
            Object[] row = {name, setting, t, on[0].pctCorrect(), on[1].areaUnderROC(pos), on[1].areaUnderPRC(pos),
                    on[0].precision(pos), on[0].recall(pos)};
            summary.add(String.format(Locale.ROOT, "%-13s %-24s %6.3f %7.2f%% %6.3f %6.3f %6.3f %6.3f %s",
                    append(row, selected ? "<-- selected" : "")));
            csv.add(String.format(Locale.ROOT, "%s,%s,%.3f,%s,%.4f,%.4f,%.4f,%.4f,%.4f,%s", name, setting, t,
                    lock.getProperty(name + ".validation_pr_auc"), row[3], row[4], row[5], row[6], row[7], selected));
        }
        byte[] table = (String.join("\n", csv) + "\n").getBytes(StandardCharsets.UTF_8);
        require(previous == null || sha256(table).equals(previous.getProperty("sha256.results")),
                "This run does not reproduce the published test_results.csv.");
        Files.write(results, table);
        var published = new Properties();
        published.setProperty("sha256.lock", sha256(lockFile));
        published.setProperty("sha256.results", sha256(results));
        store(published, manifest);

        System.out.println("==================== Summary (Test, fitted on Train + Validation, positive = readmitted) ====================");
        summary.forEach(System.out::println);
        System.out.println("saved and verified: " + results);
    }

    /** Chooses every setting, cutoff and the selected model from Train and Validation only. */
    public static Properties select(Instances train, Instances val, int pos) throws Exception {
        var lock = new Properties();
        String selected = null;
        double selectedPr = -1;
        for (String name : ORDER) {
            if (name.equals("ZeroR")) {
                ZeroR zero = new ZeroR();
                zero.buildClassifier(train);
                put(lock, name, "none", 0, evaluate(zero, train, val).areaUnderPRC(pos));
                continue;
            }
            Candidate best = null;
            Classifier bestModel = null;
            double bestPr = -1;
            for (Candidate c : models().get(name)) {
                Classifier m = untrained(c);
                m.buildClassifier(train);
                double pr = evaluate(m, train, val).areaUnderPRC(pos);
                System.out.printf(Locale.ROOT, "[Validation] %s %s PR-AUC=%.4f%n", name, c.params(), pr);
                if (pr > bestPr) { best = c; bestModel = m; bestPr = pr; }
            }
            put(lock, name, best.params(), cutoff(bestModel, val, pos), bestPr);
            if (bestPr > selectedPr) { selected = name; selectedPr = bestPr; }
        }
        lock.setProperty("selected", selected);
        return lock;
    }

    private static void put(Properties lock, String name, String setting, double cutoff, double pr) {
        lock.setProperty(name + ".setting", setting);
        lock.setProperty(name + ".cutoff", Double.toString(cutoff));
        lock.setProperty(name + ".validation_pr_auc", String.format(Locale.ROOT, "%.4f", pr));
    }

    private static Object[] append(Object[] row, Object last) {
        Object[] all = Arrays.copyOf(row, row.length + 1);
        all[row.length] = last;
        return all;
    }

    private static Properties load(Path file) throws IOException {
        var p = new Properties();
        try (var in = Files.newInputStream(file)) { p.load(in); }
        return p;
    }

    private static void store(Properties p, Path file) throws IOException {
        try (var out = Files.newOutputStream(file)) { p.store(out, null); }
    }

    private static String sha256(Path file) throws Exception {
        return sha256(Files.readAllBytes(file));
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    private static Instances read(String path) throws Exception {
        Instances data = DataSource.read(path);
        data.setClassIndex(data.numAttributes() - 1);
        return data;
    }

    /** A candidate as one unfitted classifier: one-hot and class balancing sit inside, so CV refits them per fold. */
    private static Classifier untrained(Candidate c) {
        Classifier model = c.make().get();
        if (c.oneHot()) {  // fill missing values and one-hot inside the model, so they are fitted on its training data only
            var filters = new MultiFilter();
            filters.setFilters(new Filter[]{new ReplaceMissingValues(), new NominalToBinary()});
            var encoded = new FilteredClassifier();
            encoded.setFilter(filters);
            encoded.setClassifier(model);
            model = encoded;
        }
        if (!c.balance()) return model;
        var balanced = new FilteredClassifier();
        balanced.setFilter(new ClassBalancer());
        balanced.setClassifier(model);
        return balanced;
    }

    /** Cutoff (0.05 to 0.945) with the most correct Validation rows when "readmitted" means p > cutoff. */
    public static double cutoff(Classifier fitted, Instances val, int pos) throws Exception {
        double[] p = new double[val.numInstances()];
        for (int i = 0; i < p.length; i++) p[i] = fitted.distributionForInstance(val.instance(i))[pos];
        double best = 0.5;
        int bestOk = -1;
        for (int step = 10; step < 190; step++) {
            double t = step / 200.0;
            int ok = 0;
            for (int i = 0; i < p.length; i++) if ((p[i] > t) == ((int) val.instance(i).classValue() == pos)) ok++;
            if (ok > bestOk) { bestOk = ok; best = t; }
        }
        return best;
    }

    private static Evaluation evaluate(Classifier fitted, Instances train, Instances data) throws Exception {
        var e = new Evaluation(train);
        e.evaluateModel(fitted, data);
        return e;
    }

    /** Prints the three blocks; returns the Test evaluations {at the cutoff, from probabilities}. Cutoff 0 = plain (ZeroR). */
    private static Evaluation[] report(String name, Supplier<Classifier> plain, double t,
            Instances train, Instances trainVal, Instances test, int pos) throws Exception {
        System.out.println("==================== " + name + " (cutoff " + t + ") ====================");
        Supplier<Classifier> atCutoff = t == 0 ? plain : () -> {
            var costs = new CostMatrix(2);
            costs.setElement(1 - pos, pos, t);
            costs.setElement(pos, 1 - pos, 1 - t);
            var c = new CostSensitiveClassifier();
            c.setMinimizeExpectedCost(true);
            c.setCostMatrix(costs);
            c.setClassifier(plain.get());
            return c;
        };
        Classifier c = atCutoff.get(), p = plain.get();
        c.buildClassifier(train);
        p.buildClassifier(train);

        print("Training data using " + name + "\nEvaluation results:", evaluate(c, train, train), evaluate(p, train, train), pos);

        Evaluation cv = new Evaluation(train), cvRaw = new Evaluation(train);
        cv.crossValidateModel(atCutoff.get(), train, 10, new Random(1));
        cvRaw.crossValidateModel(plain.get(), train, 10, new Random(1));
        print("10-fold cross validation evaluation results:", cv, cvRaw, pos);

        Classifier finalAtCutoff = atCutoff.get(), finalPlain = plain.get();
        finalAtCutoff.buildClassifier(trainVal);
        finalPlain.buildClassifier(trainVal);
        Evaluation on = evaluate(finalAtCutoff, trainVal, test), raw = evaluate(finalPlain, trainVal, test);
        print("Test data (held-out) evaluation results, fitted on Train + Validation:", on, raw, pos);
        return new Evaluation[]{on, raw};
    }

    private static void print(String title, Evaluation e, Evaluation raw, int pos) throws Exception {
        System.out.println(title + "\n");
        System.out.println(e.toSummaryString());
        System.out.println(e.toClassDetailsString("=== Detailed Accuracy By Class ===\n"));
        System.out.println(e.toMatrixString("===Overall Confusion Matrix===\n"));
        System.out.printf(Locale.ROOT, "Threshold-free, class readmitted (from probabilities): ROC area %.3f, PRC area %.3f%n"
                + "(the ROC/PRC columns above come from the hard decisions at the cutoff; quote this line instead)%n%n",
                raw.areaUnderROC(pos), raw.areaUnderPRC(pos));
    }
}
