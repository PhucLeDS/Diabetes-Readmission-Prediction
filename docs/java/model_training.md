# Model Training and Final Evaluation

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Complete the [Development dataset](final_dataset.md#development-dataset). Final export also needs the Preparation Test and Train + Validation splits. The rule definitions in [config/selected_rules.json](../../config/selected_rules.json) must match the Development release.

## Run the benchmark

`Benchmark.java` is self-contained. From the repository root, with JDK 21 or later and `weka.jar`:

~~~powershell
java -Xmx3g --add-opens java.base/java.lang=ALL-UNNAMED -cp "C:\Program Files\Weka-3-9-6\weka.jar" weka_java\model_training\benchmarking\Benchmark.java train.arff validation.arff test.arff
~~~

Without arguments it reads the E0 files under `../data/processed/datasets_E0_E7/E0_D00/arff/`, outside this repository. The class must contain the value `readmitted`.

It compares ZeroR, J48, Random Forest, Naive Bayes, Logistic Regression and LogitBoost. Each setting is selected by Validation PR-AUC and each cutoff by Validation accuracy; a row is positive when its probability is above the cutoff. Training and 10-fold cross-validation blocks use Train (folds are not grouped by patient). Every model is then refitted on Train + Validation and evaluated on Test. The model with the highest Validation PR-AUC is marked selected.

`outputs/benchmark` holds `lock.properties`, `test_results.csv` and `manifest.properties`, and `outputs/benchmark.log` holds the console output. A rerun reuses the lock and checks the data and result checksums. Delete `outputs/benchmark` to select again.

This command does not write `model_selection.json`, `validation_results.csv` or the other `outputs/model_training` files that [Final dataset export](final_dataset.md#final-dataset), the project report and `src/model_data.py` read. The [Model Evaluation report](../../reports/model_evaluation.md) describes the earlier PR-AUC/F1 benchmark, not this one.

## Use the datasets with Python or Weka Explorer

After Final export, load a compatible pair in Python.

~~~python
from src.model_data import load_final_dataset

x_train, y_train = load_final_dataset("train_validation")
x_test, y_test = load_final_dataset("test_for_train_validation")
~~~

The loader returns predictors and class separately and verifies the schema and release evidence. Fit any Python missing-value or categorical encoding pipeline on `x_train`, then apply that fitted pipeline to `x_test`. For development, use the matching `train` and `validation` pair.

In Weka Explorer, open `data/weka/readmission_final/train_validation.arff`, select the final `class` attribute and train the classifier. For a supplied test set, select `data/weka/readmission_final/test_for_train_validation.arff`. A model fitted on `train.arff` uses `validation.arff` or `test.arff` from the same directory.
