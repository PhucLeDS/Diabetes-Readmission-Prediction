# Model Training and Final Evaluation

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Complete the [Development dataset](final_dataset.md#development-dataset). Final export also needs the Preparation Test and Train + Validation splits. The rule definitions in [config/selected_rules.json](../../config/selected_rules.json) must match the Development release.

## Compare and lock Validation

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark --validation-only
~~~

On the first run, Benchmark compares 14 settings from five families, selects by Validation PR-AUC and chooses a threshold by Validation F1. `outputs/model_training/validation_results.csv` records the best setting per family. `model_selection.json` locks the setting and threshold. If a valid lock already exists, the command verifies and reuses it. Next, [export the Final dataset](final_dataset.md#final-dataset) before evaluating the selected model.

## Refit and evaluate

~~~bash
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark
~~~

Benchmark uses the locked model and threshold, refits on Train + Validation and evaluates `test_for_train_validation`. It writes `test_results.csv`, `test_confusion_matrix.csv` and `model_evaluation_manifest.json` to `outputs/model_training`. An existing valid evaluation is verified and reused. From a fresh Development release, the full Benchmark command can also lock Validation and create Final if they do not yet exist.

The console presents Weka’s default class decisions. Threshold-dependent CSV metrics use the threshold selected on Validation, so the two confusion matrices can differ. The [Model Evaluation report](../../reports/model_evaluation.md) explains the numbers.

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
