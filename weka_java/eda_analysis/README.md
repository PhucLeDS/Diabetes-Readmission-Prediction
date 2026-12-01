# Java Weka EDA and Analysis

The shared Weka build compiles EDA, Analysis, Data Mining, and Model Training.
EDA and Analysis read the verified Preparation data used by the Python workflow.
The foundation check exports a sample table and chart from the full prepared cohort.
Run the Preparation notebooks first if their datasets, audits, or manifest are missing.

## Module layout

| Directory | Contents |
| --- | --- |
| `eda/` | EDA tables, charts, HTML pages and their JSON definitions |
| `analysis/` | Readmission comparisons, charts and HTML pages |
| `weka_java/shared/` | Weka inputs, validation, export helpers and report stylesheet |
| `weka_java/test/` | JUnit checks grouped by the Java package they exercise |
| `weka_java/target/` | Local Maven build outputs and runtime dependencies |

## Build from Git Bash

Set `JAVA_HOME` to a JDK 25 installation and `WEKA_JAR` to the
`weka.jar` from the Weka 3.9.7 distribution. The paths below are examples
for Windows.

```bash
export JAVA_HOME="C:/Program Files/Java/jdk-25.0.4.1"
export PATH="/c/Program Files/Java/jdk-25.0.4.1/bin:$PATH"
WEKA_JAR="C:/Program Files/Weka-3-9-7/weka.jar"
MODULE="weka_java"

mvn -version
sha256sum "$WEKA_JAR"

mvn -f "$MODULE/pom.xml" org.apache.maven.plugins:maven-install-plugin:3.1.4:install-file \
  "-Dfile=$WEKA_JAR" "-DgroupId=local.weka" "-DartifactId=weka" "-Dversion=3.9.7" \
  "-Dpackaging=jar" "-DgeneratePom=true"

mvn -f "$MODULE/pom.xml" package
```

Expected SHA-256 for the Weka JAR:

```text
e60ffffbebbb49d1805a2b77075c869706802af93b8e876a8e0ac9a435698cc3
```

The module verifies the loaded JAR's version and checksum. The local Maven
coordinate identifies this distribution JAR. The separate Maven Central artifact
`nz.ac.waikato.cms.weka:weka-dev:3.9.7` reports `3.9.8-SNAPSHOT` at runtime.
To use IntelliJ, import this module's POM after installing the local artifact
and select JDK 25 for the project and Maven runner.

## Run Data Mining

From the repository root after generating the Preparation ARFF files:

```bash
CP="weka_java/target/classes;weka_java/target/dependency/*"

java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" discretization.DiscretizationRunner
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationRuleReport
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationExpansionReport
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationSubgroupReport
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" clustering.ClusteringReport
java --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" feature_selection.FeatureSelectionReport
```

Discretization fits on Train and writes `train.arff` and `validation.arff` to
`data/weka/discretized/`. Pattern Mining reads those two splits. The rule report
requires all five definitions in `config/selected_rules.json` to pass the
Train and Validation criteria. It exports their metrics and the counts of
rows whose predictors match each antecedent.

Clustering fits on the original numeric Train predictors, and the cluster
profiles cover Train and Validation in the original units. Feature Selection
exports the Train ranking with the top 20 marked. All CSV reports go to
`outputs/data_mining/`.

## Export the model-ready readmission dataset

Run after generating the Preparation cohort, split manifest, and ARFF exports.
From the repository root:

```bash
CP="weka_java/target/classes;weka_java/target/dependency/*"
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" data_mining.FinalDatasetExport development
```

Development fits the discretizer and K-Means on Train, confirms the configured
rules on Train and Validation, then publishes `train` and `validation`. Read
`outputs/data_mining/readmission_development_manifest.json` to find the artifact
paths, checksums, fitting scope, and missing-value audit.

`FinalDatasetExport final` runs after Model Training creates
`outputs/model_training/model_selection.json` with `model`, `parameters`,
`threshold`, and `development_manifest_sha256`. It verifies the lock, refits
on Train + Validation, and publishes the complete `final_dataset_manifest.json`.
Both commands accept an optional project root after the stage for isolated runs.
Re-running a stage verifies existing files and rejects any differing artifacts.

| Fit data | Compatible evaluation files |
| --- | --- |
| `train` | `validation`, `test` |
| `train_validation` | `test_for_train_validation` |

The CSVs and fitted schemas are under `data/processed/readmission_final/`. Load
a split in Python with `src.model_data.load_final_dataset(split)`, which returns
predictors and class separately. The ARFFs are under `data/weka/readmission_final/`.
In Weka Explorer, select the last attribute as the class and use a compatible
ARFF as the supplied test set. Each format represents the same values, including
missing values for categories outside the fitting domain.

## Run the foundation check

From the repository root, using Git Bash on Windows:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  shared.FoundationSmoke . "$MODULE/target/smoke"
```

For an existing checkout, build from `weka_java/pom.xml`. The build classes and
runtime dependencies are under `weka_java/target/`.

On macOS or Linux, use `:` as the Java classpath separator. The command writes
one CSV, one PNG, and a manifest under `target/smoke`. The manifest records the
input and output checksums. Running the command again preserves identical files.
Pass `--overwrite` as the last argument to replace a differing sample deliberately.

## Export the EDA overview for verification

From the repository root after building the module:

```bash
java -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  eda.EdaOverview . "$MODULE/target/eda-overview-check"
```

The overview includes 28 tables for cohort selection, field definitions, completeness,
distributions, admission context, and laboratory recording. The requested verification
directory contains the CSV files and `eda_overview_manifest.json` under
`tables/eda/java`.

## Export the complete Java EDA

Run from the repository root after building the Maven module:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  eda.EdaExport
```

The export writes 42 CSV tables and a manifest in `outputs/tables/eda/java/`,
14 PNG figures in `outputs/figures/eda/java/`, and an offline HTML report
starting at `outputs/html/eda/java/index.html`. Open that page in a browser to browse
the six topics and follow links to the figures and source tables. Keep the
report, table, and figure directories under the same output root when sharing
the results.

Use `--output-dir <directory>` to verify the export in a separate location.
To refresh an earlier Java export in place, pass `--overwrite` after reviewing
the existing outputs.

## Export the complete Java Analysis

Run from the repository root after building the Maven module:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  analysis.AnalysisExport
```

The export reads the verified Preparation artifacts and Analysis configuration.
It writes 29 CSV tables and an Analysis manifest to `outputs/tables/analysis/java/`,
five PNG figures to `outputs/figures/analysis/java/`, and an offline report
starting at `outputs/html/analysis/java/index.html`. Open that page to read the four
analysis directions and their Weka evaluation references. Keep the report, tables,
and figures under the same output root when sharing the results.

Use `--output-dir <directory>` to write a separate copy or `--overwrite` to
replace differing generated artifacts after reviewing the changes. Analysis
describes the full prepared cohort, including Test patients. Apply the comparison
protocol on the appropriate evaluation split.

## Verify Python and Java results

Run these commands from the repository root with the project Python environment active.
Build the module first. Choose an empty output directory so all four exports are fresh.

```bash
MODULE="weka_java"
CHECK="$MODULE/target/parity-check"
CP="$MODULE/target/classes;$MODULE/target/dependency/*"

python -m src.eda.export --output-dir "$CHECK"
python -m src.analysis.export --output-dir "$CHECK"
java -Djava.awt.headless=true -cp "$CP" eda.EdaExport --output-dir "$CHECK"
java -Djava.awt.headless=true -cp "$CP" analysis.AnalysisExport --output-dir "$CHECK"
python "$MODULE/eda_analysis/verify_exports.py" --output-dir "$CHECK"
```

On macOS and Linux use a colon between the two classpath entries.
The same verifier can check the regular exports with `--output-dir outputs`.

| Phase | CSV tables | Data rows | Data cells | Figures | Java HTML pages |
| --- | ---: | ---: | ---: | ---: | ---: |
| EDA | 42 | 2,817 | 20,124 | 14 | 7 |
| Analysis | 29 | 592 | 8,411 | 5 | 5 |

The verifier compares headers, row order, labels, missing fields and numeric values.
Designated numeric columns accept equivalent decimal representations such as `1` and
`1.0` with zero tolerance. It verifies manifest checksums for inputs and artifacts,
plus offline navigation, source table links and figure coverage. Maven runs the two
chart evidence tests when the prepared cohort is available. They compare the Java
plot datasets with the source tables. Each backend renders its own PNG files.

For presentation, open `html/eda/java/index.html` and `html/analysis/java/index.html` under
the chosen output directory. Start with the cohort and follow the four Analysis
directions. Read the within-group readmission rate alongside the number of cases
the group covers. Compare the two laboratory recording rates within admission type
6 as well as across the cohort. For diagnoses, distinguish codes seen in three
positions from the total number of diagnoses recorded. All of these comparisons
describe the full cohort, including Test patients. Use Train and Validation for
model or rule selection.

**Reading note for the original Python Analysis notebook.** In the Zero prior visits
stratum, the Diabetes-only minus neither-observed difference is **−1.32 percentage
points** at two decimal places. The notebook commentary displays −1.31. The exported
table (`diagnosis_pair_outcomes.csv`), Java report and written Analysis report give
the underlying value or its corrected rounding.
