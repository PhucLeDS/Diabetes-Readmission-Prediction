"""Generate the supplemental report figures from the aggregate snapshots."""

import csv
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt
import numpy as np


ASSETS = Path(__file__).resolve().parent
RULES = tuple(f"rule_{index:02d}" for index in range(1, 6))
SPLITS = ("train", "validation", "test", "train_validation", "test_for_train_validation")


def read_rows(relative_path):
    with (ASSETS / "tables" / relative_path).open(encoding="utf-8", newline="") as stream:
        return list(csv.DictReader(stream))


def save_figure(figure, relative_path):
    destination = ASSETS / "figures" / relative_path
    destination.parent.mkdir(parents=True, exist_ok=True)
    figure.savefig(destination, bbox_inches="tight")
    plt.close(figure)


def main():
    plt.rcParams.update({
        "font.family": "DejaVu Sans",
        "font.size": 10,
        "figure.dpi": 140,
        "axes.spines.top": False,
        "axes.spines.right": False,
    })

    preparation = json.loads(
        (ASSETS / "tables/preparation/preparation_manifest.json").read_text(encoding="utf-8")
    )
    flow = preparation["cohort"]["flow"]
    figure, axis = plt.subplots(figsize=(8.4, 4.3))
    positions = np.arange(len(flow))
    series = (
        (-0.18, "encounters", "Encounters", "#28739a"),
        (0.18, "patients", "Patients", "#b4613c"),
    )
    for offset, field, label, color in series:
        values = [stage[field] for stage in flow]
        bars = axis.bar(positions + offset, values, width=0.36, label=label, color=color)
        axis.bar_label(bars, labels=[f"{value:,}" for value in values], padding=3)
    axis.set_xticks(positions, ["Cleaned", "Eligible", "Cohort"])
    axis.set(ylabel="Count", title="Cohort selection by stage",
             ylim=(0, max(stage["encounters"] for stage in flow) * 1.16))
    axis.legend(frameon=False)
    save_figure(figure, "preparation/cohort_flow.png")

    bin_rows = read_rows("data_mining/readmission_rates_by_bin.csv")
    bins = [
        row for row in bin_rows
        if row["feature"] == "number_inpatient" and row["split"] == "Validation"
    ]
    figure, axis = plt.subplots(figsize=(9, 4.5))
    rates = [float(row["positive_rate_pct"]) for row in bins]
    bars = axis.bar(["0 visits", "1 visit", "2 visits", "3+ visits"], rates,
                    color="#28739a", width=0.62)
    labels = [
        f'{int(row["positive_count"]):,}/{int(row["count"]):,}\n'
        f'{float(row["positive_rate_pct"]):.2f}%'
        for row in bins
    ]
    axis.bar_label(bars, labels=labels, padding=4)
    axis.set(ylim=(0, 100), ylabel="Readmission rate within bin (%)",
             title="Validation · Outcome by prior inpatient visits")
    save_figure(figure, "data_mining/inpatient_bins.png")

    rules = read_rows("data_mining/selected_rules.csv")
    positions = np.arange(len(rules))
    labels = [row["rule_id"] for row in rules]
    antecedents = [int(row["validation_antecedent_count"]) for row in rules]
    joints = [int(row["validation_joint_count"]) for row in rules]
    confidence = [float(row["validation_confidence"]) * 100 for row in rules]
    figure, (counts_axis, confidence_axis) = plt.subplots(1, 2, figsize=(10.5, 4.6))
    counts_axis.bar(positions - 0.18, antecedents, width=0.36,
                    label="Antecedent matches", color="#8a9ca8")
    counts_axis.bar(positions + 0.18, joints, width=0.36,
                    label="Joint matches", color="#28739a")
    counts_axis.set_xticks(positions, labels)
    counts_axis.set(ylabel="Patients", title="Coverage and joint matches")
    counts_axis.legend(fontsize=8, frameon=False)
    bars = confidence_axis.bar(positions, confidence, color="#b4613c", width=0.6)
    confidence_axis.bar_label(bars, labels=[f"{value:.1f}%" for value in confidence], padding=3)
    confidence_axis.set_xticks(positions, labels)
    confidence_axis.set(ylim=(0, 100), ylabel="Confidence (%)", title="Among antecedent matches")
    figure.suptitle("Five selected rules · Validation")
    figure.tight_layout()
    save_figure(figure, "data_mining/selected_rules.png")

    profile_rows = read_rows("data_mining/cluster_profiles.csv")
    profiles = [
        row for row in profile_rows if row["fit_split"] == "train" and row["split"] == "train"
    ]
    labels = [row["cluster"] for row in profiles]
    sizes = [int(row["rows"]) for row in profiles]
    stays = [float(row["mean_time_in_hospital"]) for row in profiles]
    figure, (size_axis, stay_axis) = plt.subplots(1, 2, figsize=(10, 4))
    bars = size_axis.bar(labels, sizes, color="#28739a")
    size_axis.bar_label(bars, labels=[f"{value:,}" for value in sizes], padding=3, fontsize=9)
    size_axis.set(ylim=(0, max(sizes) * 1.22), ylabel="Patients", title="Patients by cluster")
    bars = stay_axis.bar(labels, stays, color="#b4613c")
    stay_axis.bar_label(bars, labels=[f"{value:.2f}" for value in stays], padding=3)
    stay_axis.set(ylim=(0, max(stays) * 1.25), ylabel="Mean days", title="Length of stay")
    figure.suptitle("Cluster profiles · Train fit")
    figure.tight_layout()
    save_figure(figure, "data_mining/clusters.png")

    ranking = list(reversed(read_rows("data_mining/feature_selection_ranking.csv")))
    values = [float(row["symmetrical_uncertainty"]) for row in ranking]
    colors = ["#28739a" if row["selected"] == "True" else "#b7c3ca" for row in ranking]
    figure, axis = plt.subplots(figsize=(8.5, 10))
    axis.barh([row["predictor"] for row in ranking], values, color=colors)
    axis.set(xlabel="Symmetrical Uncertainty", title="Ranking of 32 predictors · Train")
    axis.text(0.99, 0.02, "Blue: top 20", transform=axis.transAxes,
              ha="right", va="bottom")
    save_figure(figure, "data_mining/feature_ranking.png")

    final = json.loads(
        (ASSETS / "tables/data_mining/final_dataset_manifest.json").read_text(encoding="utf-8")
    )
    rates = np.array([
        [
            final["splits"][split]["flag_1_counts"][rule]
            / final["splits"][split]["rows"] * 100
            for rule in RULES
        ]
        for split in SPLITS
    ])
    figure, axis = plt.subplots(figsize=(8.5, 4.6))
    maximum_rate = max(35, float(rates.max()))
    heatmap = axis.imshow(rates, aspect="auto", cmap="Blues", vmin=0, vmax=maximum_rate)
    axis.set_xticks(range(len(RULES)), RULES)
    axis.set_yticks(range(len(SPLITS)), SPLITS)
    axis.set_title("Share of rule flags equal to 1 by dataset")
    for row_index, row in enumerate(rates):
        for column_index, rate in enumerate(row):
            color = "white" if rate > maximum_rate * 0.6 else "#203746"
            axis.text(column_index, row_index, f"{rate:.1f}%",
                      ha="center", va="center", color=color)
    figure.colorbar(heatmap, ax=axis, label="Antecedent matches / patients in file (%)")
    save_figure(figure, "data_mining/flag_coverage.png")

    validation = read_rows("model_training/validation_results.csv")
    labels = [row["model"] for row in validation]
    scores = [float(row["pr_auc"]) for row in validation]
    colors = ["#28739a" if row["selected"] == "True" else "#9aacb7" for row in validation]
    figure, axis = plt.subplots(figsize=(8, 4))
    bars = axis.bar(labels, scores, color=colors)
    axis.bar_label(bars, labels=[f"{score:.4f}" for score in scores], padding=4)
    axis.axhline(float(validation[0]["base_rate"]), color="#a14f2a", linestyle="--",
                 label="Validation positive prevalence")
    axis.set(ylim=(0, 1), ylabel="PR-AUC", title="Best setting per model family · Validation")
    axis.legend(frameon=False, loc="upper right")
    save_figure(figure, "model_training/validation_pr_auc.png")

    matrix_rows = read_rows("model_training/test_confusion_matrix.csv")
    counts = {
        (row["actual_class"], row["predicted_class"]): int(row["rows"])
        for row in matrix_rows
    }
    labels = ("readmitted", "not_readmitted")
    matrix = np.array([[counts[(actual, predicted)] for predicted in labels] for actual in labels])
    figure, axis = plt.subplots(figsize=(6.8, 5))
    heatmap = axis.imshow(matrix, cmap="Blues")
    axis.set_xticks(range(len(labels)), labels)
    axis.set_yticks(range(len(labels)), labels)
    threshold = float(read_rows("model_training/test_results.csv")[0]["threshold"])
    axis.set(xlabel=f"Predicted class at threshold {threshold:g}", ylabel="Actual class",
             title="Confusion matrix · Final Test")
    for row_index, row in enumerate(matrix):
        for column_index, count in enumerate(row):
            color = "white" if count > matrix.max() / 2 else "#203746"
            axis.text(column_index, row_index, f"{count:,}",
                      ha="center", va="center", fontsize=15, color=color)
    figure.colorbar(heatmap, ax=axis, label="Patients")
    save_figure(figure, "model_training/test_confusion.png")


if __name__ == "__main__":
    main()

