# Discretization

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Preparation must provide `data/weka/train.arff` and `validation.arff`, the cohort, split manifest and ARFF audit. The runner verifies input provenance and split roles before fitting.

## Run

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" discretization.DiscretizationRunner
~~~

The runner fits on Train and transforms Train and Validation. It writes the two ARFFs and `discretization_manifest.json` under `data/weka/discretized/`. Four CSVs are written under `outputs/data_mining/`, covering cut points, bin counts, readmission rates and split summaries.

Add `--overwrite` after reviewing an intended replacement, then regenerate dependent reports. The [Discretization report](../../reports/discretization.md) explains the intervals and denominators. Continue with [Pattern Mining](pattern_mining.md).
