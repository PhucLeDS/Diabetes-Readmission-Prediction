"""Check artifact reconciliation and read-back for Analysis."""

from collections import Counter, defaultdict
from hashlib import sha256
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import SkipTest, TestCase

from src.analysis.export import INPUT_PATHS, MANIFEST_PATH, TABLE_DIR, export_analysis
from src.io_utils import read_csv, read_json, sha256_file
from src.paths import PROJECT_ROOT


class AnalysisExportTests(TestCase):
    @classmethod
    def setUpClass(cls):
        missing = [str(path.relative_to(PROJECT_ROOT)) for path in INPUT_PATHS.values() if not path.is_file()]
        if missing:
            raise SkipTest("Analysis export requires prepared inputs. Missing: " + ", ".join(missing))
        cls.output_dir = Path(cls.enterClassContext(TemporaryDirectory(prefix="analysis-export-test-")))
        cls.manifest = read_json(export_analysis(cls.output_dir))

    def test_manifest_matches_the_inputs_and_all_exported_artifacts(self):
        self.assertTrue(self.manifest["scope"]["includes_test_patients"])
        self.assertEqual(self.manifest["scope"]["outcome_counts"], {"not_readmitted": 41479, "readmitted": 28511})
        self.assertEqual(self.manifest["inputs"].keys(), INPUT_PATHS.keys())
        for name, entry in self.manifest["inputs"].items():
            self.assertEqual(entry["path"], INPUT_PATHS[name].relative_to(PROJECT_ROOT).as_posix())
            content = (PROJECT_ROOT / entry["path"]).read_bytes()
            if name in {"analysis_config", "preparation_config", "target_config"}:
                self.assertEqual(entry["checksum_mode"], "LF line endings")
                content = content.replace(b"\r\n", b"\n")
            else:
                self.assertEqual(entry["checksum_mode"], "exact file bytes")
            self.assertEqual(entry["sha256"], sha256(content).hexdigest())

        files = {
            path.relative_to(self.output_dir): sha256_file(path)
            for path in self.output_dir.rglob("*") if path.is_file()
        }
        files.pop(MANIFEST_PATH)
        self.assertEqual(Counter(path.suffix for path in files), {".csv": 29, ".png": 5})
        self.assertEqual({path.as_posix(): digest for path, digest in files.items()}, self.manifest["artifact_sha256"])
        self.assertEqual(MANIFEST_PATH, Path("tables/analysis/python/analysis_manifest.json"))
        for path in files:
            root = "tables" if path.suffix == ".csv" else "figures"
            self.assertEqual(path.parent, Path(root) / "analysis" / "python", path)
        for path in (p for p in files if p.suffix == ".csv"):
            content = (self.output_dir / path).read_bytes()
            self.assertNotIn(b"\r", content)
            columns = read_csv(self.output_dir / path).columns
            self.assertTrue({"encounter_id", "patient_nbr"}.isdisjoint(columns))

    def test_csv_read_back_preserves_categories_and_evaluation_reference(self):
        def read_table(name):
            return read_csv(self.output_dir / TABLE_DIR / f"{name}.csv")

        labs = read_table("lab_results_by_outcome").to_dict(orient="records")
        none_counts = {row["column"]: int(row["patients"]) for row in labs if row["value"] == "None"}
        self.assertEqual(none_counts, {"A1Cresult": 57144, "max_glu_serum": 66641})
        self.assertTrue(all(not row["percent_of_recorded_results"] for row in labs if row["value"] == "None"))
        evaluation_table = read_table("analysis_evaluation_map")
        self.assertNotIn("status", evaluation_table.columns)
        evaluation = evaluation_table.to_dict(orient="records")
        self.assertEqual(evaluation_table.columns.tolist(), [
            "direction_id", "direction", "finding", "limitation", "weka_comparison", "metrics",
            "evaluation_dataset", "source_tables",
        ])
        self.assertEqual([row["direction_id"] for row in evaluation], [
            "cohort_composition", "prior_service_use", "clinical_documentation", "diagnosis_coding",
        ])
        self.assertEqual([row["direction"] for row in evaluation], [
            "Cohort composition and outcome coverage",
            "Prior service use and admission context",
            "Laboratory recording and treatment documentation",
            "Diagnosis burden and coding coverage",
        ])
        self.assertIn("9,849 of 28,511", evaluation[1]["finding"])
        self.assertIn("215/246", evaluation[2]["finding"])
        for row in evaluation:
            self.assertTrue(all((self.output_dir / TABLE_DIR / name).is_file()
                                for name in row["source_tables"].split(", ")))

    def test_stage_and_readmission_counts_reconcile(self):
        def read_table(name):
            return read_csv(self.output_dir / TABLE_DIR / f"{name}.csv")

        grouped = defaultdict(int)
        expected = {"cleaned": 101766, "eligible": 99343, "cohort": 69990}
        for row in read_table("cohort_stage_composition").to_dict(orient="records"):
            stage = row["stage"]
            grouped[stage, row["attribute"]] += int(row["count"])
            self.assertEqual(int(row["stage_total"]), expected[stage])
            self.assertEqual(row["unit"], "patients" if stage == "cohort" else "encounters")
        self.assertEqual(grouped, {
            (stage, attribute): count for stage, count in expected.items()
            for attribute in ("age", "discharge_disposition_id", "discharge_status")
        })

        status = read_table("discharge_status_sensitivity").set_index("discharge_status")
        self.assertEqual(status.loc["unclear_description", ["patients", "readmissions"]].tolist(), ["3252", "1136"])
        self.assertAlmostEqual(
            float(status.at["all_patients", "readmission_rate_difference_pp"]),
            100 * (28511 / 69990 - 27375 / 66738),
        )
        baseline = {"no_recorded_prior_visits": (51784, 18662), "any_recorded_prior_visit": (18206, 9849)}
        summary = read_table("prior_history_by_admission_type")
        counts = summary.astype({"patients": int, "readmissions": int})
        observed = counts.groupby("history_group")[["patients", "readmissions"]].sum()
        self.assertEqual({key: tuple(row) for key, row in observed.iterrows()}, baseline)
        selected = counts.loc[counts["selected_for_detail"].eq("True")]
        self.assertEqual(set(selected["admission_type_id"]), {"1", "2", "3"})
        stays = read_table("stay_by_admission_type_and_history").astype({"patients": int, "readmissions": int})
        keys = ["admission_type_id", "history_group"]
        self.assertEqual(
            stays.groupby(keys)[["patients", "readmissions"]].sum().to_dict(),
            selected.set_index(keys)[["patients", "readmissions"]].to_dict(),
        )
        self.assertTrue(stays["cohort_size"].eq("69990").all())

    def test_clinical_context_reconciles_with_eda_counts(self):
        recording = read_csv(self.output_dir / TABLE_DIR / "lab_recording_by_context.csv")
        counts = recording.astype({"patients": int, "readmissions": int})
        totals = counts.groupby("stratification")[["patients", "readmissions"]].sum()
        self.assertTrue(totals["patients"].eq(69990).all())
        self.assertTrue(totals["readmissions"].eq(28511).all())
        both = counts.loc[counts["recording_pattern"].eq("both")].set_index(["stratification", "stratum"])
        group = both.loc[("admission_type_id", "6")]
        self.assertEqual(group[["patients", "pattern_patients", "stratum_patients"]].tolist(), [215, "246", "4516"])
        self.assertEqual(group["description"], "NULL")
        self.assertAlmostEqual(float(group["percent_of_pattern"]), 100 * 215 / 246)
        self.assertAlmostEqual(float(group["percent_of_stratum"]), 100 * 215 / 4516)

        insulin = read_csv(self.output_dir / TABLE_DIR / "insulin_metformin_outcomes.csv").set_index("metformin_status")
        self.assertEqual(insulin.loc["recorded", ["patients", "insulin_patients"]].tolist(), ["7298", "35722"])
        flag = read_csv(self.output_dir / TABLE_DIR / "medication_flag_reconciliation.csv")
        matches = flag.loc[flag["excluded_status"].eq("matching_status_recorded")].set_index("source_flag")
        self.assertEqual(matches["patients"].to_dict(), {"diabetesMed": "34", "change": "1"})

    def test_diagnosis_partitions_and_coverage_reconcile(self):
        counts = read_csv(self.output_dir / TABLE_DIR / "diagnosis_count_outcomes.csv").set_index("number_diagnoses")
        self.assertEqual(counts.at["9", "patients"], "30719")
        self.assertEqual(sum(int(counts.at[str(level), "patients"]) for level in range(10, 17)), 73)
        positions = read_csv(self.output_dir / TABLE_DIR / "diabetes_diagnosis_position_outcomes.csv").astype(
            {"patients": int, "patients_with_incomplete_coding": int},
        )
        full = positions.loc[positions["scope"].eq("full_cohort")].set_index("diabetes_position")
        mapped = positions.loc[positions["scope"].eq("all_three_mapped")].set_index("diabetes_position")
        self.assertEqual(full["patients"].sum(), 69990)
        self.assertEqual(full["patients"].to_dict(), {"primary": 5748, "secondary_only": 21830, "not_observed": 42412})
        self.assertEqual(mapped["patients"].sum(), 68706)
        self.assertTrue((full["patients"] - full["patients_with_incomplete_coding"]).eq(mapped["patients"]).all())
        pair = read_csv(self.output_dir / TABLE_DIR / "diagnosis_pair_outcomes.csv").astype(
            {"patients": int, "readmissions": int},
        )
        overall = pair.loc[pair["history_group"].eq("all_patients")].set_index("diagnosis_pair")
        stratified = pair.loc[pair["history_group"].ne("all_patients")]
        self.assertEqual(overall.at["both", "patients"], 13607)
        self.assertEqual(
            stratified.groupby("diagnosis_pair")[["patients", "readmissions"]].sum().to_dict(),
            overall[["patients", "readmissions"]].to_dict(),
        )
