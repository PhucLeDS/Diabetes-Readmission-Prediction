package benchmarking;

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
     * validation F1. Test data is never touched here.
     */
    public static Tuned tune(Development d, List<Candidate> grid) throws Exception {
        Tuned best = null;
        for (Candidate c : grid) {
            long start = System.currentTimeMillis();
            var model = Trainer.train(c, d.train());
            Evaluation ev = Metrics.predict(model, d.val());
            double threshold = Metrics.bestF1Threshold(ev, d.pos());
            Scores s = Metrics.score(ev, d.pos(), threshold);
            System.out.printf("  val  %-12s %-24s thr=%.3f roc=%.4f pr=%.4f f1=%.4f (%ds)%n", c.model(), c.params(),
                    threshold, s.roc(), s.pr(), s.f1(), (System.currentTimeMillis() - start) / 1000);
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
