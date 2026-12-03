# Pattern Mining

Follow the [Java build and classpath guide](README.md) before running the commands below.

## Inputs

Run [Discretization](discretization.md) to create both ARFFs, four CSVs and the manifest from the same fit. The selected definitions are in [config/selected_rules.json](../../config/selected_rules.json). The runner verifies the handoff before mining.

## Export the three reports

~~~bash
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationRuleReport
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationExpansionReport
java -Xmx1536m --add-opens java.base/java.lang=ALL-UNNAMED -cp "$CP" pattern_mining.AssociationSubgroupReport
~~~

The outputs under `outputs/data_mining` include `association_part1_rules.csv`, `selected_rules.csv`, `rule_flag_counts.csv`, `association_part2_comparisons.csv` and the two `association_part3_subgroups` tables. If a selected rule fails its confirmation criteria, publication stops and the inputs, configuration and mined results need review.

The commands accept `--overwrite` after reviewing existing outputs. The [Pattern Mining report](../../reports/pattern_mining.md) explains support, confidence, lift and coverage. Continue with [Clustering](clustering.md).
