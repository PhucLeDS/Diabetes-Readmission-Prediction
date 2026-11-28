"""Check exclusive diagnosis groups and sensitivity to incomplete codes."""

from unittest import TestCase

import pandas as pd

from src.analysis.data import ANALYSIS_CONFIG_PATH, AnalysisInputs
from src.analysis.diagnosis import profile_diagnosis_outcomes
from src.io_utils import read_json


class DiagnosisOutcomeTests(TestCase):
    def test_repeated_codes_and_incomplete_positions_are_counted_once(self):
        index = [4, 9, 12]
        predictors = pd.DataFrame({
            "diag_1_group": ["Diabetes", "Circulatory", ""],
            "diag_2_group": ["Diabetes", "Diabetes", "Unmapped"],
            "diag_3_group": ["Diabetes", "Circulatory", "Missing"],
            "number_diagnoses": pd.array([9, 10, None], dtype="Int64"),
            "number_outpatient": [0, 1, 0], "number_emergency": [0, 0, 0], "number_inpatient": [0, 0, 0],
        }, index=index)
        target = pd.Series(["readmitted", "not_readmitted", "not_readmitted"], index=index)
        tables = profile_diagnosis_outcomes(AnalysisInputs(predictors, target, read_json(ANALYSIS_CONFIG_PATH)))
        pair = tables["diagnosis_pair_outcomes"].set_index(["history_group", "diagnosis_pair"])
        self.assertEqual(pair.loc[("all_patients", "diabetes_only"), "patients"], 1)
        self.assertEqual(pair.loc[("all_patients", "both"), "patients"], 1)
        self.assertEqual(pair.loc[("all_patients", "neither_observed"), "patients_with_incomplete_coding"], 1)
        positions = tables["diabetes_diagnosis_position_outcomes"].set_index(["scope", "diabetes_position"])
        self.assertEqual(positions.loc[("all_three_mapped", "not_observed"), "patients"], 0)
        self.assertTrue(pd.isna(positions.loc[("all_three_mapped", "primary"), "readmission_rate_difference_pp"]))
        coverage = tables["diagnosis_position_coverage"].set_index(["missing_positions", "unmapped_positions"])
        self.assertEqual(coverage.loc[(2, 1), "patients"], 1)
        counts = tables["diagnosis_count_outcomes"].set_index("number_diagnoses")
        self.assertEqual(counts.loc["10", "readmission_rate_percent"], 0)
        self.assertEqual(counts.loc["missing", "patients"], 1)
