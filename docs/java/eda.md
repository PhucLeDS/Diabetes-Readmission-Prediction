# Java EDA

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Complete [Python Preparation](../python/preparation.md). Cleaned encounters, the representative cohort, full-prepared CSV, raw lookup, audits and manifest must match the configuration. Export Python EDA and Analysis first when comparing the backends.

## Export

~~~bash
java "-Djava.awt.headless=true" --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" eda.EdaExport
~~~

`outputs/eda/java` receives 42 CSVs, 14 PNGs and a manifest. The [EDA report](../../reports/eda.md) explains the results. The [Python EDA guide](../python/eda.md) covers the Python export.

Use `--output-dir` for a different output root and `--overwrite` after reviewing an intended replacement. Continue with [Java Analysis](analysis.md).
