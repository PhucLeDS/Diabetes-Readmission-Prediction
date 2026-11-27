"""Check undefined rates and missing values in stratified Analysis."""

from unittest import TestCase

import pandas as pd

from src.analysis.data import ANALYSIS_CONFIG_PATH, AnalysisInputs, CohortContext
from src.analysis.prior_visits import profile_prior_visits
from src.analysis.service_context import profile_service_context
from src.io_utils import read_json


class ServiceContextTests(TestCase):
    def test_missing_history_and_stratum_with_no_reference_patients(self):
        predictors = pd.DataFrame({
            "number_outpatient": [1, 0, 0], "number_emergency": [0, pd.NA, 0], "number_inpatient": [0, 1, 0],
            "time_in_hospital": [1, 4, 7], "num_lab_procedures": [2, 3, 4],
            "num_procedures": [0, pd.NA, 1], "num_medications": [1, 2, 3],
        }, dtype="Int64")
        target = pd.Series(["readmitted", "readmitted", "not_readmitted"])
        source = pd.DataFrame({
            "age": ["[60-70)", "[50-60)", "[50-60)"],
            "admission_type_id": ["1", "2", "2"],
            "admission_source_id": ["1", "", "1"],
        })
        context = CohortContext(source, source, source, {
            "admission_type_id": {"1": "Emergency", "2": "NULL"}, "admission_source_id": {"1": "Referral"},
        })
        analysis = AnalysisInputs(predictors, target, read_json(ANALYSIS_CONFIG_PATH), context)
        tables = profile_service_context(analysis, profile_prior_visits(analysis).prior_visit_summary)

        types = tables["prior_history_by_admission_type"].set_index(["admission_type_id", "history_group"])
        no_reference = types.loc[("1", "any_recorded_prior_visit")]
        self.assertEqual(no_reference["readmission_rate_percent"], 100)
        self.assertTrue(pd.isna(no_reference["readmission_rate_difference_pp"]))
        self.assertTrue(no_reference["reference_small_group"])
        self.assertEqual(types.loc[("2", "unknown"), "lookup_status"], "unclear_description")
        self.assertEqual(types.loc[("2", "unknown"), "readmissions"], 1)

        counts = tables["prior_service_count_outcomes"].set_index(["service", "visit_count"])
        self.assertEqual(counts.loc[("number_emergency", "missing"), "patients"], 1)
        sources = tables["prior_history_by_admission_source"]
        self.assertEqual(sources.loc[sources["lookup_status"].eq("missing"), "patients"].sum(), 1)
        services = tables["current_services_by_admission_type_and_history"]
        self.assertEqual(services.loc[services["measure"].eq("num_procedures"), "missing"].sum(), 1)

        source["admission_type_id"] = ""
        tables = profile_service_context(analysis, profile_prior_visits(analysis).prior_visit_summary)
        self.assertTrue(tables["stay_by_admission_type_and_history"].empty)
        services = tables["current_services_by_admission_type_and_history"]
        self.assertTrue(services.empty)
        self.assertTrue({"q1", "median", "q3"}.issubset(services.columns))
