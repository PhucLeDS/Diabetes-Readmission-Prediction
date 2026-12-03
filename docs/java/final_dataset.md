# Final Dataset

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Development dataset

### Inputs

The stage requires Preparation, the split manifest, Train and Validation ARFFs, and [config/selected_rules.json](../../config/selected_rules.json). The exporter fits Discretization and K-Means on Train, confirms the five rules on Train and Validation, and creates five flags and one cluster.

### Export

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" data_mining.FinalDatasetExport development
~~~

The CSV directory `data/processed/readmission_final` receives `train.csv`, `validation.csv` and `train_schema.json`. The ARFF directory `data/weka/readmission_final` receives `train.arff` and `validation.arff`. `outputs/data_mining/readmission_development_manifest.json` records fitting scope, membership, schema and checksums.

The exporter protects published files. If Development changes, dependent Validation selection and Final outputs must be recomputed in a consistent clean run. The [Final Dataset report](../../reports/final_dataset.md) explains the schema and fitting scopes.

The Final export below needs a Validation lock in `outputs/model_training`. The current [benchmark](model_training.md#run-the-benchmark) does not write it.

## Final dataset

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" data_mining.FinalDatasetExport final
~~~

The command verifies Development and the Validation evidence before reading Test. It refits transformations on Train + Validation and publishes five CSV/ARFF pairs with `final_dataset_manifest.json`. The two Test files contain the same patients and use different transformation fits.
