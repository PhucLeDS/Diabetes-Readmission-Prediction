# Python EDA

EDA describes the complete prepared cohort, including patients assigned to Test. It uses the data and audits produced by Preparation.

## Inputs

Complete [Preparation](preparation.md). EDA reads the full-prepared CSV, cleaned encounters, representative cohort, `IDS_mapping.csv`, feature audit, preparation manifest and relevant configuration.

## Run

Open [the EDA notebook](../../notebooks/03_eda.ipynb), select the project kernel and run every cell. Export the default tables, figures and manifest from a terminal with the Python environment active.

~~~bash
python -m src.eda.export
~~~

To write a separate export, choose a different output root.

~~~bash
python -m src.eda.export --output-dir outputs/eda-check
~~~

The exporter creates `eda/python` under the chosen output root. The default is `outputs/eda/python`. Add `--overwrite` only after reviewing an intended replacement of different existing outputs.

## Outputs and next stage

The export contains 42 CSVs, 14 PNGs and `eda_manifest.json`. `eda_findings.csv` summarizes the observations and `eda_analysis_directions.csv` records four directions for further analysis. The [EDA report](../../reports/eda.md) explains their denominators and context.

The stage can run independently once its Preparation inputs are valid. Continue with [Python Analysis](analysis.md) or [Java EDA](../java/eda.md).
