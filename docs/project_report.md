# Offline Project Report

Follow the [Java build and classpath guide](java/README.md) before running the commands below.

## Inputs

Preparation, the Data Mining tables and their manifests, `final_dataset_manifest.json`, and locked model results must exist. Run the three Pattern Mining exporters, Clustering and Feature Selection again if their report manifests are missing. Export Python EDA and Analysis first to compare both backends. ProjectReport invokes the Java EDA and Analysis exporters.

## Generate the report

~~~bash
java -Xmx1536m "-Djava.awt.headless=true" --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" shared.ProjectReport
~~~

Open `outputs/index.html`. The page uses `outputs/report.css`, tables and figures under `outputs`, and linked datasets under `data`. Use `--output-dir <directory>` for a separate destination on the same filesystem root. Add `--overwrite` after reviewing an intended replacement.

## Verify the exports

When Python and Java outputs are both under `outputs`, run the verifier from the repository root with Python active.

~~~bash
python weka_java/eda_analysis/verify_exports.py --output-dir outputs --report
~~~

The verifier compares Python and Java tables and manifests, checks figures and links, and verifies selected report tables and locked model figures against their sources. Generated tables and figures must be created on a new checkout.

## Reproduce the supplemental report tables

This needs an existing Validation lock in `outputs/model_training`, which the current [benchmark](java/model_training.md#run-the-benchmark) does not write. With a lock present, run:

~~~bash
java -Xmx1536m "-Djava.awt.headless=true" --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" shared.ReportSupplement
~~~

The command verifies the lock, fits its selected setting on Train and aggregates Validation predictions at the locked threshold. It also fits the optional clustering profiles for Train + Validation. The standard mining tables, locked selection, and Final Test outputs are unchanged. The command writes three CSVs below `outputs/report_supplement/` with the same relative paths as their counterparts in `reports/assets/tables/`.

| Supplemental table | Contents |
| --- | --- |
| `data_mining/clustering_fit_including_refit.csv` | Initialization scores for both fitting scopes |
| `data_mining/cluster_profiles_including_refit.csv` | Cluster profiles from Train, Validation and the Train + Validation refit |
| `model_training/validation-group-outcomes.csv` | Validation confusion counts and rates by reporting group |

Use `--overwrite` to replace an existing supplemental export after reviewing the inputs.
