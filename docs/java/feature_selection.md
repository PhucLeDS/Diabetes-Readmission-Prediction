# Feature Selection

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs and export

The stage needs the verified Train ARFF and Preparation evidence.

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" feature_selection.FeatureSelectionReport
~~~

`outputs/data_mining/feature_selection_ranking.csv` contains 32 predictors, their Symmetrical Uncertainty scores and the top-20 `selected` flags. Add `--overwrite` after reviewing differing existing output. The [Feature Selection report](../../reports/feature_selection.md) explains the ranking and its scope.

This stage can run independently after Preparation. The dataset used for training keeps all 32 original predictors. Continue with the [Development dataset](final_dataset.md#development-dataset).
