# Weka model training

The benchmark trains Any Readmission classifiers on the 38-predictor
[model-ready dataset](../eda_analysis/README.md#export-the-model-ready-readmission-dataset).
Development uses Train and Validation. The benchmark locks the winner by
Validation PR-AUC and its threshold by Validation F1. It then refits that
setting on Train + Validation and scores it on the matching Final Test split.

| Component | Responsibility |
|---|---|
| `model/DataLoader.java` | Loads Development and Final separately after validating schema and membership |
| `model/Encoder.java` | Fits the Logistic model's missing-value and nominal-encoding filters |
| `model/Trainer.java` | Defines the model settings and fits the selected training data |
| `benchmarking/Tuner.java` | Compares settings on Validation within each model family |
| `benchmarking/Benchmark.java` | Locks the Validation winner, runs final export, and evaluates the refitted model |

The five model families are Logistic, NaiveBayes, J48, RandomForest, and LogitBoost.
Exact PR-AUC ties retain the first setting or model in the configured order.

## Build and run from Git Bash

Use JDK 25 and the verified Weka 3.9.7 distribution JAR as described in the
[shared build instructions](../eda_analysis/README.md#build-from-git-bash).
Generate the model-ready Development export before running the benchmark.

```bash
mvn -f weka_java/pom.xml package
CP="weka_java/target/classes;weka_java/target/dependency/*"
TEST_CP="weka_java/target/test-classes;$CP"

java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$TEST_CP" test.PipelineTest
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$TEST_CP" test.RealDataTest
```

Use `:` between classpath entries on macOS and Linux. Both Benchmark and
RealDataTest accept an optional repository root for isolated runs.

The benchmark writes five reports under `outputs/model_training/`:

- `validation_results.csv` records the best setting per family and identifies the winner.
- `model_selection.json` locks the model, parameters, threshold and Development checksum.
- `test_results.csv` and `test_confusion_matrix.csv` report the refitted winner.
- `model_evaluation_manifest.json` records the checksums for the completed evaluation.

Re-running the benchmark verifies the locked selection and completed reports.
Validation also confirmed the five association rules, so its scores describe
Development. The earlier EDA and Analysis described the full cohort, including
Test, and the evaluation manifest records that scope.

## Reading the metrics

- **Accuracy, precision, recall, F1** use the threshold tuned on Validation, not 0.5.
- **ROC-AUC, PR-AUC** need no threshold. PR-AUC is the main ranking metric; a random model scores
  the positive rate.
- **Brier** checks the probabilities (lower is better; always predicting the positive rate p
  scores p(1-p)). J48 and RandomForest train on class-balanced weights, so their probabilities are
  pushed toward the minority class and their Brier is worse even when their ranking is good.
- Weka's PR area is close to, but not computed exactly like, scikit-learn's `average_precision`.

## Tuning

Each model's settings live in `Trainer.models()`. The tuner tries every setting, keeps the best
Validation PR-AUC, and never reads the holdout.

| Model | Setting that matters | Why |
|---|---|---|
| Logistic | `ridge` | Controls regularization on the model-ready predictors |
| NaiveBayes | `discretize` | Normal vs discretized numeric predictors |
| J48 | `minNumObj`, Laplace on | Small leaves memorise noise and give 0/1 probabilities |
| RandomForest | `minLeaf` | Leaf size 1 overfits this noisy target |
| LogitBoost | `iterations` | More boosting rounds, more time |

Keep grids small (each setting is retrained). If the best setting is the last in its list, extend
the list in that direction. Run `PipelineTest` after any change.
