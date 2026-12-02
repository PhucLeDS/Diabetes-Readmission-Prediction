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

Discretization verifies the Preparation splits, fits cut points on Train, and
applies them to Train and Validation. It writes two ARFF files to
`data/weka/discretized/` and four CSV tables to `outputs/data_mining/`.
The handoff manifest in the ARFF directory records checksums for all six files
and identifies the verified Preparation audit. Each bin's baseline rate uses
rows with an observed value for that feature and an observed class in the
corresponding split. Identical outputs can be reused. Pass `--overwrite` after
reviewing a change that requires replacing existing outputs, including the
move to LF line endings in the discretized ARFF files.

Pattern Mining verifies both discretized ARFF files and all four CSV tables
against the handoff manifest before mining on Train. If using `--bin-mapping`,
place it alongside the four verified CSV tables. Its contents must match the
verified bin summary. The rule report requires all five definitions in
`config/selected_rules.json` to pass the Train and Validation criteria.
It exports their metrics and the counts of rows whose predictors match each
antecedent. The rule's consequent is used for evaluation only.

Clustering verifies Train and Validation against Preparation and fits on
eight numeric predictors before discretization. Its profiles show original
units. Use `--include-refit` to also verify and profile a separate
Train + Validation fit. Its rows carry `fit_split=train_validation`. The
report opens no Test ARFF in either mode.

Feature Selection verifies Train and exports its ranking with the top 20
marked. Missing-value replacement and numeric binning support scoring.
Transform keeps the original values of the selected columns and requires the
same header used for fitting. This ranking is exploratory. The model-ready
dataset includes all 32 original predictors.

By default the reports write to `outputs/data_mining/` and can be rerun if
the outputs are identical. Pass `--overwrite` after reviewing any intended
change that replaces existing reports.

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

To generate or verify the Validation lock without opening Test, run:

```bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" benchmarking.Benchmark --validation-only
```

`FinalDatasetExport final` verifies `model_selection.json`,
`validation_results.csv` and the current Development manifest before opening
Test. It refits on Train + Validation and publishes the five CSV/ARFF pairs
with the complete `final_dataset_manifest.json`. An earlier lock cannot be
reused if its Development manifest changed. To rebuild in that case, use a
clean output location and recompute the Validation comparison and lock.
Both export stages accept an optional project root. Re-running a stage verifies
existing files and rejects any differing artifacts.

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
`eda/java`.

## Export the complete Java EDA

Run from the repository root after building the Maven module:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  eda.EdaExport
```

The export writes 42 CSV tables, 14 PNG figures and a manifest to
`outputs/eda/java/`. The project report uses the same exporter.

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
It writes 29 CSV tables, five PNG figures and a manifest to
`outputs/analysis/java/`. The project report uses the same exporter.

Use `--output-dir <directory>` to write a separate copy or `--overwrite` to
replace differing generated artifacts after reviewing the changes. Analysis
describes the full prepared cohort, including Test patients. Apply the comparison
protocol on the appropriate evaluation split.

## Generate the offline project report

After exporting Preparation, the final mining dataset and Model Training results,
run this from the repository root with the Maven module built:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  shared.ProjectReport
```

Open `outputs/index.html` to browse the stages in one page. The command exports
the Java EDA and Analysis tables and figures used by the report and reads the
existing results for all other stages. Run the Python exports first to include
links to their manifests. Keep the report with `report.css` and its relative
`outputs/` and `data/` paths when sharing it.

Use `--output-dir <directory>` on the same filesystem root for a separate
report export, or `--overwrite` after reviewing an intended replacement.

## Verify Python and Java results

Run these commands from the repository root with the project Python environment active.
Build the module first. Choose an empty output directory to reproduce all phase exports and the report.

```bash
MODULE="weka_java"
CHECK="$MODULE/target/parity-check"
CP="$MODULE/target/classes;$MODULE/target/dependency/*"

python -m src.eda.export --output-dir "$CHECK"
python -m src.analysis.export --output-dir "$CHECK"
java -Djava.awt.headless=true -cp "$CP" shared.ProjectReport --output-dir "$CHECK"
python "$MODULE/eda_analysis/verify_exports.py" --output-dir "$CHECK" --report
```

On macOS and Linux use a colon between the two classpath entries.
The same verifier can check the regular exports with `--output-dir outputs --report`.

| Phase | CSV tables | Data rows | Data cells | Figures |
| --- | ---: | ---: | ---: | ---: |
| EDA | 42 | 2,817 | 20,124 | 14 |
| Analysis | 29 | 592 | 8,411 | 5 |

The verifier compares headers, row order, labels, missing fields and numeric values.
Designated numeric columns accept equivalent decimal representations such as `1` and
`1.0` with zero tolerance. It verifies manifest checksums for inputs and artifacts,
and, with the report option, offline navigation, source table links, figure coverage and dataset links. Maven runs the two
chart evidence tests when the prepared cohort is available. They compare the Java
plot datasets with the source tables. Each backend renders its own PNG files.

For presentation, open `index.html` under the chosen output directory. Start with the cohort and follow the four Analysis
directions. Read the within-group readmission rate alongside the number of cases
the group covers. Compare the two laboratory recording rates within admission type
6 as well as across the cohort. For diagnoses, distinguish codes seen in three
positions from the total number of diagnoses recorded. All of these comparisons
describe the full cohort, including Test patients. Use Train and Validation for
model or rule selection.
