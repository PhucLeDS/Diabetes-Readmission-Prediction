package benchmarking;

import java.time.Duration;
import java.util.List;

import benchmarking.Metrics.Scores;
import model.DataLoader.Development;
import model.Trainer;
import model.Trainer.Candidate;
import weka.classifiers.Evaluation;

/** Step 4 - TUNE: choose each model's setting and decision threshold on the validation split. */
public final class Tuner {

    /** The selected setting and its Validation threshold and scores. */
    public record Tuned(Candidate cand, double threshold, Scores val) {}

    private Tuner() {}

    /**
     * Train every setting of one model on train, keep the one with the best validation PR-AUC
     * for Any Readmission, then pick the threshold with the best
     * validation accuracy. Test data is never touched here.
     */
    public static Tuned tune(Development d, List<Candidate> grid) throws Exception {
        Tuned best = null;
        for (Candidate c : grid) {
            System.err.printf("[Validation] %s %s%n", c.model(), c.params());
            long start = System.nanoTime();
            var fitted = Trainer.trainWithData(c, d.train());
            long built = System.nanoTime();
            Evaluation ev = Metrics.predict(fitted.classifier(), d.val());
            long tested = System.nanoTime();
            ExplorerConsole.printEvaluation(System.out, fitted.classifier(),
                    Metrics.forExplorer(fitted.trainingData(), d.val(), ev),
                    Duration.ofNanos(built - start), Duration.ofNanos(tested - built));
            double threshold = Metrics.bestAccuracyThreshold(ev, d.pos());
            Scores s = Metrics.score(ev, d.pos(), threshold);
            if (Double.isFinite(s.pr()) && (best == null || s.pr() > best.val().pr())) {
                best = new Tuned(c, threshold, s);
            }
        }
        if (best == null) {
            throw new IllegalStateException("No candidate produced a finite Validation PR-AUC.");
        }
        return best;
    }
}
