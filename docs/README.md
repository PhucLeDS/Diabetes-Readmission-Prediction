# Workflow guides

Use this page to find the input requirements and commands for each stage. The [project README](../README.md) introduces the study, results and limitations. The [reports](../reports/) explain the published findings.

Start with the [environment setup guide](setup.md) to prepare Python and Java. Commands in the stage guides use Git Bash on Windows from the repository root. The Java build guide also gives the Windows PowerShell classpath.

Create the data/raw directory and supply diabetic_data.csv and IDS_mapping.csv before running Preparation. Generated data and outputs are local. The aggregate snapshots in reports/assets support reading the reports after cloning.

## Execution order

| Step | Guide | Required inputs and result |
| --- | --- | --- |
| Preparation | [Python Preparation](python/preparation.md) | The two raw files and configuration. Creates the cohort, split files and Preparation audits. |
| EDA | [Python EDA](python/eda.md) and [Java EDA](java/eda.md) | Preparation outputs. Each backend writes its own descriptive tables and figures. |
| Analysis | [Python Analysis](python/analysis.md) and [Java Analysis](java/analysis.md) | Preparation outputs. Each backend writes outcome comparisons. |
| Discretization | [Discretization](java/discretization.md) | Verified Preparation Train and Validation. Produces the discretized handoff. |
| Pattern Mining | [Pattern Mining](java/pattern_mining.md) | The complete Discretization handoff. Mines and confirms the selected rules. |
| Clustering | [Clustering](java/clustering.md) | Verified original Preparation Train and Validation. Produces cluster profiles. |
| Feature Selection | [Feature Selection](java/feature_selection.md) | Verified Preparation Train. Produces an exploratory ranking. |
| Development dataset | [Development export](java/final_dataset.md#development-dataset) | Preparation splits and selected-rule configuration. Produces model-ready Train and Validation. |
| Validation selection | [Compare and lock Validation](java/model_training.md#compare-and-lock-validation) | Development dataset. Locks the model and threshold. |
| Final dataset | [Final export](java/final_dataset.md#final-dataset) | Preparation, Development and the Validation lock. Produces the final fit and matching Test representations. |
| Final evaluation | [Refit and evaluate](java/model_training.md#refit-and-evaluate) | Final dataset and Validation lock. Produces Test metrics. |
| Project report | [Offline project report](project_report.md) | Phase exports and locked model results. Creates and verifies the integrated HTML report. |

Before a Java stage, follow [Java build and classpath](java/README.md). Each stage can also run independently once the inputs listed in its guide are available. Discretization feeds Pattern Mining. Clustering and Feature Selection use the original Preparation splits. EDA and Analysis describe the full cohort, including Test patients.

## Documentation map

| Location | Purpose |
| --- | --- |
| [Project README](../README.md) | Study, data, workflow overview, selected findings and limits. |
| [Environment setup](setup.md) | Python dependencies, notebook kernel and Java prerequisites. |
| [Python Preparation](python/preparation.md) | Notebook sequence, inputs and exported cohort and split files. |
| [Python EDA](python/eda.md) | Python notebook and descriptive exports. |
| [Python Analysis](python/analysis.md) | Python notebook and outcome comparison exports. |
| [Java build and classpath](java/README.md) | Shared Java build, classpath and working directory. |
| [Java EDA](java/eda.md) | Java descriptive exports. |
| [Java Analysis](java/analysis.md) | Java outcome comparison exports. |
| [Discretization](java/discretization.md) | Fit cuts and export the handoff for rules. |
| [Pattern Mining](java/pattern_mining.md) | Export selected rules, extensions and subgroup comparisons. |
| [Clustering](java/clustering.md) | Fit K=5 and export cluster profiles. |
| [Feature Selection](java/feature_selection.md) | Explore the Train predictor ranking. |
| [Final Dataset](java/final_dataset.md) | Export Development and Final CSV/ARFF datasets. |
| [Model Training](java/model_training.md) | Lock Validation selection and evaluate Final Test. |
| [Project Report](project_report.md) | Generate and verify the offline HTML and supplemental tables. |

## Reports map

| Report | What it explains |
| --- | --- |
| [Preparation](../reports/preparation.md) | Cleaning, cohort, predictor selection, target and split. |
| [EDA](../reports/eda.md) | Cohort composition, distributions, missingness, laboratory records, medication and diagnosis. |
| [Analysis](../reports/analysis.md) | Readmission patterns across prior service use, admission context, clinical records and diagnosis representation. |
| [Discretization](../reports/discretization.md) | Cut points, bins and outcomes within each bin. |
| [Pattern Mining](../reports/pattern_mining.md) | Rules, coverage, support, confidence and validation. |
| [Clustering](../reports/clustering.md) | K=5 profiles and the two fitting scopes. |
| [Feature Selection](../reports/feature_selection.md) | Symmetrical Uncertainty ranking and its scope. |
| [Final Dataset](../reports/final_dataset.md) | Features, fitting scopes, CSV/ARFF schema and compatible splits. |
| [Model Evaluation](../reports/model_evaluation.md) | Validation selection, Test metrics and group results. |
| [Glossary](../reports/glossary.md) | Column names, units, denominators and measures. |
| [Report assets](../reports/assets/) | Aggregate tables, manifests, figures and the supplemental figure generator used by the reports. |
