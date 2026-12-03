# Clustering

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs and default export

Preparation must provide verified Train and Validation ARFFs. Clustering uses the eight original numeric predictors.

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" clustering.ClusteringReport
~~~

`outputs/data_mining/clustering_fit.csv` records ten initializations. `cluster_profiles.csv` describes Train and Validation using centers fitted on Train.

To add the Train + Validation refit to the same two tables, run the following after reviewing any existing output.

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" clustering.ClusteringReport --include-refit --overwrite
~~~

Rows for the refit have `fit_split=train_validation`. The [Clustering report](../../reports/clustering.md) explains both fits and cluster labels. This stage can run independently after Preparation. Continue with [Feature Selection](feature_selection.md).
