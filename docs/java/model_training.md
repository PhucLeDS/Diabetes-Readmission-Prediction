# Model Training and Final Evaluation

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Complete the [Development dataset](final_dataset.md#development-dataset). Final export also needs the Preparation Test and Train + Validation splits. The rule definitions in [config/selected_rules.json](../../config/selected_rules.json) must match the Development release.

## Compare and lock Validation

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark --validation-only
~~~

On the first run, Benchmark compares 14 settings from five families using Validation PR-AUC. It chooses the threshold with the highest Validation accuracy from 0.050 to 0.945 in steps of 0.005 and keeps the lower threshold when accuracy ties. `outputs/model_training/validation_results.csv` records the best setting per family, and `model_selection.json` locks the selected setting and its threshold. An existing valid lock is verified and reused. The `--validation-only` command stops at the lock. Next, [export the Final dataset](final_dataset.md#final-dataset) before evaluating the selected model.

## Refit and evaluate

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark
~~~

On the first full run, Benchmark refits the locked model on Train + Validation and evaluates `test_for_train_validation` at its locked threshold. It writes `test_results.csv`, `test_confusion_matrix.csv` and `model_evaluation_manifest.json` to `outputs/model_training`. From a fresh Development release, the command can also lock Validation and create Final. A rerun with a valid evaluation manifest verifies and reuses those published results, then recomputes the console comparison.

The Explorer blocks printed during tuning and official Final evaluation use Weka’s default class decisions. The official CSV uses the locked threshold. The [Model Evaluation report](../../reports/model_evaluation.md) explains the published numbers.

The full command prints an additional comparison on every run. It shows Training and 10-fold cross-validation on Development Train, Test after fitting on Train + Validation, and a summary table for ZeroR and the five families. Each family uses its Validation setting and threshold, with a positive decision when the probability is at least that threshold. ZeroR uses Weka’s default decision. The cross-validation starts from features already created on all of Train, and Validation helped confirm the rules. The comparison is printed to the console. The official Test files contain the result for the model selected by Validation PR-AUC.

A lock written with the earlier F1 threshold is rejected. To select again, remove `outputs/model_training`, `outputs/data_mining/final_dataset_manifest.json`, `data/processed/readmission_final/train_validation_schema.json` and the `test`, `train_validation` and `test_for_train_validation` CSV and ARFF files under `data/processed/readmission_final` and `data/weka/readmission_final`. Keep the Development `train` and `validation` files.

## Export the five locked model settings

After locking Validation and creating the Final dataset, run this command from the project root.

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.LockedModelExport
~~~

The command takes an optional project-root path. It verifies the Validation lock and Final release, fits the best setting from each family on `train_validation.arff`, and uses `test_for_train_validation.arff` to compare probabilities, decisions at the locked threshold, and metrics before and after reload. It publishes the bundle after all five models pass. To replace earlier files with differing content, rerun with `--overwrite`.

| Family | Binary in `outputs/model_training/models/` |
| --- | --- |
| J48 | `DECISIONTREE.model` |
| RandomForest | `RANDOMFOREST.model` |
| NaiveBayes | `NAIVEBAYES.model` |
| Logistic | `LOGISTIC.model` |
| LogitBoost | `LOGITBOOST.model` |

Each version 2 binary contains the fitted classifier, an empty training header, and the model setting and threshold. Prediction checks that the setting and threshold in the binary match the JSON. Its same-name JSON file records the setting, decision threshold, class, training ARFF checksum, and the checksums of the Validation lock and Final manifest. Keep each pair together and load binaries from trusted sources. The loader rejects version 1 bundles. Run the export again with `--overwrite` to replace locked version 1 models, or rerun `train-evaluate --overwrite` to recreate a model from supplied files. The export records the Test row count, maximum probability difference, and verified metrics in `outputs/model_training/model_export_verification.csv`.

## Load a binary and predict

Use the published model with a compatible model-ready ARFF. The ARFF must use the same feature transformations and nominal domains as the model's fitting data. For the exported models, use the Train + Validation transformation scope. The final `class` attribute can contain missing values for prediction.

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.ClassificationRunner predict --model "outputs/model_training/models/RANDOMFOREST.model" --input "data/weka/readmission_final/test_for_train_validation.arff" --output "outputs/model_training/predictions.csv"
~~~

The CSV records the one-based input row number, probability of `readmitted`, and class assigned by the stored threshold. To train and evaluate a single model on supplied files, use `train-evaluate` with separate Train and Test paths. Resolve relative paths from the command's working directory and quote paths that contain spaces. The paths must point to different files. Each Test row must have weight 1 so all reported evaluation metrics use the same patient counts.

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.ClassificationRunner train-evaluate --train "data/weka/readmission_final/train_validation.arff" --test "/absolute/path/to/test_for_train_validation.arff" --algorithm RandomForest --setting "trees=200;minLeaf=100" --threshold 0.560 --out-dir "outputs/model_training/supplied"
~~~

## Use the datasets with Python or Weka Explorer

After Final export, load a compatible pair in Python.

~~~python
from src.model_data import load_final_dataset

x_train, y_train = load_final_dataset("train_validation")
x_test, y_test = load_final_dataset("test_for_train_validation")
~~~

The loader returns predictors and class separately and verifies the schema and release evidence. Fit any Python missing-value or categorical encoding pipeline on `x_train`, then apply that fitted pipeline to `x_test`. For development, use the matching `train` and `validation` pair.

In Weka Explorer, open `data/weka/readmission_final/train_validation.arff`, select the final `class` attribute and train the classifier. For a supplied test set, select `data/weka/readmission_final/test_for_train_validation.arff`. A model fitted on `train.arff` uses `validation.arff` or `test.arff` from the same directory.

## Run independently

For Validation only, create Development and use `--validation-only`. A Final evaluation needs a matching Final release and Validation lock. After changes to configuration, Development data or feature construction, regenerate Development, selection, Final and evaluation together in a consistent clean run. Continue with the [offline project report](../project_report.md).
