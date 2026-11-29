# Java Weka EDA and Analysis

This Maven module reads the verified Preparation data used by the Python workflow.
The foundation check exports a sample table and chart from the full prepared cohort.
Run the Preparation notebooks first if their datasets, audits, or manifest are missing.

## Build from Git Bash

Set `JAVA_HOME` to a JDK 25 installation and `WEKA_JAR` to the
`weka.jar` from the Weka 3.9.7 distribution. The paths below are examples
for Windows.

```bash
export JAVA_HOME="C:/Program Files/Java/jdk-25.0.4.1"
export PATH="/c/Program Files/Java/jdk-25.0.4.1/bin:$PATH"
WEKA_JAR="C:/Program Files/Weka-3-9-7/weka.jar"
MODULE="weka_java/eda_analysis"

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

## Run the foundation check

From the repository root, using Git Bash on Windows:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  readmission.shared.FoundationSmoke . "$MODULE/target/smoke"
```

On macOS or Linux, use `:` as the Java classpath separator. The command writes
one CSV, one PNG, and a manifest under `target/smoke`. The manifest records the
input and output checksums. Running the command again preserves identical files.
Pass `--overwrite` as the last argument to replace a differing sample deliberately.

## Export the EDA overview for verification

From the repository root after building the module:

```bash
java -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  readmission.eda.EdaOverview . "$MODULE/target/eda-overview-check"
```

The overview includes 28 tables for cohort selection, field definitions, completeness,
distributions, admission context, and laboratory recording. The requested verification
directory contains the CSV files and `eda_overview_manifest.json` under
`tables/eda/java`.

## Export the complete Java EDA

Run from the repository root after building the Maven module:

```bash
java -Djava.awt.headless=true -cp "$MODULE/target/classes;$MODULE/target/dependency/*" \
  readmission.eda.EdaExport
```

The export writes 42 CSV tables and a manifest in `outputs/tables/eda/java/`,
14 PNG figures in `outputs/figures/eda/java/`, and an offline HTML report
starting at `outputs/eda/java/index.html`. Open that page in a browser to browse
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
  readmission.analysis.AnalysisExport
```

The export reads the verified Preparation artifacts and Analysis configuration.
It writes 29 CSV tables and an Analysis manifest to `outputs/tables/analysis/java/`,
five PNG figures to `outputs/figures/analysis/java/`, and an offline report
starting at `outputs/analysis/java/index.html`. Open that page to read the four
analysis directions and their Weka evaluation references. Keep the report, tables,
and figures under the same output root when sharing the results.

Use `--output-dir <directory>` to write a separate copy or `--overwrite` to
replace differing generated artifacts after reviewing the changes. Analysis
describes the full prepared cohort, including Test patients. Apply the comparison
protocol on the appropriate evaluation split.
