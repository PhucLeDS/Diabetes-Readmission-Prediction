# Python Preparation

Preparation reads the two source files, creates the cohort and exports split CSVs, ARFFs and audits. Run it from the repository root with the project Python environment and Jupyter kernel configured.

## Inputs

Download and extract the archive from the [UCI dataset page](https://archive.ics.uci.edu/dataset/296/diabetes-130-us-hospitals-for-years-1999-2008). Create `data/raw/` and place `diabetic_data.csv` and `IDS_mapping.csv` in it. The loader verifies their SHA-256 checksums:

| File | SHA-256 |
| --- | --- |
| `diabetic_data.csv` | `0689e7ec031237dc63031b938805c48377748761a3b26acab621567afa24df97` |
| `IDS_mapping.csv` | `f1bb82b471cb34649352597572c9b1fb00bd27f77b9f5a22a03dc3eb1039749e` |

The notebooks use `config/preparation.json`, `config/target_mapping.json` and `config/split.json`.

## Run the notebooks

Start JupyterLab from the repository root with `python -m jupyterlab`, or open the notebooks in VS Code. Select the project kernel and run every cell. Complete each notebook before running the next.

1. [Data loading](../../notebooks/00_data_loading.ipynb) reads the source, checks its schema and describes the initial data.
2. [Data preparation](../../notebooks/01_data_preparation.ipynb) creates the cleaned encounters, representative cohort, full prepared CSV and preparation audits.
3. [Split and export](../../notebooks/02_split_export.ipynb) partitions patients, exports CSV and ARFF files, and records the split manifest and ARFF audit.

Each notebook shows stage summaries and writes generated data to the repository’s configured paths.

## Outputs

- `data/interim/cleaned.csv` and `data/interim/cohort.csv` contain cleaned encounters and representative records.
- `data/processed/full_prepared.csv` has 69,990 rows, two IDs, 32 predictors and the original outcome.
- `data/processed/train.csv`, `validation.csv`, `test.csv` and `train_validation.csv` contain 32 predictors and the binary class.
- `data/weka/` contains the full-prepared ARFF and compatible split ARFFs.
- `outputs/preparation/` contains cleaning, cohort, feature and ARFF audits, the split manifest and preparation manifest.

Under the locked configuration, Train has 44,794 patients, Validation 11,198 and Test 13,998. The feature audit has 53 rows. Identical outputs can be reused. If an existing output differs, identify the cause and regenerate dependent outputs in a consistent clean run.

Continue with [Python EDA](eda.md) or [Python Analysis](analysis.md). The [Preparation report](../../reports/preparation.md) explains the resulting counts.
