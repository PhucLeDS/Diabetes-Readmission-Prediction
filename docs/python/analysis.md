# Python Readmission Analysis

Analysis compares patient and case counts, within-group rates and differences across the full cohort. The descriptive results include patients assigned to Test.

## Inputs

Complete [Preparation](preparation.md). Analysis reads the prepared cohort, intermediate data and audits, `IDS_mapping.csv`, `config/analysis.json` and related Preparation configuration. The [EDA report](../../reports/eda.md) explains the four directions.

## Run

Open [the Analysis notebook](../../notebooks/04_analysis.ipynb), select the project kernel and run every cell. Export the default results from the repository root with the Python environment active.

~~~bash
python -m src.analysis.export
~~~

To write to a separate output root, run:

~~~bash
python -m src.analysis.export --output-dir outputs/analysis-check
~~~

The exporter creates `analysis/python` under the chosen output root. Add `--overwrite` after reviewing an intended replacement of differing outputs.

## Outputs and next stage

`outputs/analysis/python` contains 29 CSVs, five PNGs and `analysis_manifest.json`. `analysis_evaluation_map.csv` identifies comparisons to recalculate on the same Weka evaluation patients. The [Analysis report](../../reports/analysis.md) explains the groups, denominators and interpretation.

The stage can run independently once its Preparation inputs are valid. Continue with [Java Analysis](../java/analysis.md) or [Java Data Mining](../README.md).
