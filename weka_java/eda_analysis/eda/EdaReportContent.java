package eda;

import java.util.List;
import java.util.Map;

final class EdaReportContent {
    record Figure(String name, String title, String description, String table, boolean supporting) {}

    record Section(String id, String title, String introduction, List<Figure> figures,
                   List<String> observations, List<String> tables) {}

    static final List<Section> SECTIONS = List.of(
            new Section("cohort-quality", "Cohort & Data Quality",
                    "Follow the encounter selection flow, then review completeness, source codes and the recorded outcome.",
                    List.of(
                            new Figure("outcome_distributions", "Recorded readmission labels",
                                    "The original labels and the binary outcome count the same patients.",
                                    "outcome_distribution", false)),
                    List.of("Cohort selection", "Discharge eligibility", "Multiple eligible encounters",
                            "Empty fields"),
                    List.of("cohort_flow", "discharge_eligibility_profile", "discharge_patient_overlap",
                            "eligible_encounters_per_patient", "representative_encounter_profile", "missing_summary",
                            "missing_patterns", "special_values", "column_dictionary", "source_feature_decisions",
                            "nominal_profile", "outcome_distribution")),
            new Section("patient-encounter", "Patient & Encounter Profile",
                    "Read from demographics and admission context to recorded service use in the prior year, then to services during the representative encounter.",
                    List.of(
                            new Figure("demographic_distributions", "Patient demographics",
                                    "Counts describe age bands and the race and gender categories recorded in the source.",
                                    "nominal_frequency", false),
                            new Figure("admission_distributions", "Admission types and sources",
                                    "The charts distinguish mapped codes from codes with unclear or unavailable descriptions.",
                                    "admission_descriptions", true),
                            new Figure("admission_type_source", "Admission source within each admission type",
                                    "Each row describes the source mix for one admission type using that type's patient count.",
                                    "admission_type_source", true),
                            new Figure("prior_visit_distributions", "Recorded service use in the prior year",
                                    "The left panels compare zero and positive counts. The right panels show the positive counts only.",
                                    "numeric_frequency", false),
                            new Figure("age_prior_visit_distributions", "Prior service use by age band",
                                    "Each percentage uses all patients in the corresponding age band.",
                                    "age_prior_visits", true),
                            new Figure("encounter_numeric_distributions", "Counts and stay length in the representative encounter",
                                    "The panels show the patient counts for stay length, procedures, medications and diagnoses.",
                                    "numeric_frequency", false),
                            new Figure("stay_service_distributions", "Services by length of stay",
                                    "Lines show medians by stay length and bands show the first to third quartile.",
                                    "stay_service_summary", true)),
                    List.of(),
                    List.of("nominal_frequency", "numeric_profile", "numeric_frequency", "admission_descriptions",
                            "admission_lookup", "admission_type_source", "age_by_admission", "numeric_by_admission",
                            "prior_visit_coverage", "prior_visit_positive_profile", "age_prior_visits",
                            "stay_service_summary")),
            new Section("laboratory", "Laboratory Records",
                    "Start with result coverage by history and admission type. Then read the level distributions among patients with each recorded result.",
                    List.of(
                            new Figure("lab_recording_by_prior_history", "Laboratory recording by prior service use",
                                    "Each bar uses the patients in its prior-history group.",
                                    "lab_recording_by_prior_history", false),
                            new Figure("lab_recording_by_admission_type", "Laboratory recording by admission type",
                                    "Each bar uses the patients in its admission type. Code 6 has a NULL lookup description.",
                                    "lab_recording_by_characteristic", false),
                            new Figure("laboratory_result_distributions", "Recorded results by test",
                                    "Coverage uses the whole cohort. Result levels use the patients with that test's recorded result.",
                                    "laboratory_results", false)),
                    List.of(),
                    List.of("lab_recording_patterns", "lab_recording_by_prior_history",
                            "lab_recording_by_characteristic", "laboratory_results")),
            new Section("medication", "Medication Records",
                    "Review recorded statuses, changes in dose and medication combinations before comparing the retained fields with the source flags.",
                    List.of(
                            new Figure("medication_distributions", "Recorded medication statuses and summary flags",
                                    "The chart counts patients with a retained medication status of Steady, Up or Down and shows the source flag counts.",
                                    "medication_status", false)),
                    List.of(),
                    List.of("medication_status", "medication_count_distribution", "insulin_medication_pairs",
                            "medication_flag_reconciliation", "medication_flags")),
            new Section("diagnosis", "Diagnosis Records",
                    "Start with the total diagnosis count, then inspect the three available code positions and how their coverage affects the diagnosis groups.",
                    List.of(
                            new Figure("diagnosis_group_distributions", "Diagnosis groups by position",
                                    "The any-position panel counts each patient once per group.",
                                    "diagnosis_summary", false),
                            new Figure("diagnosis_group_gain", "Coverage gained by including both secondary positions",
                                    "Both series use the full cohort as the denominator.",
                                    "diagnosis_group_gain", false)),
                    List.of("Diagnosis count distribution", "Diagnosis depth and overlap"),
                    List.of("diagnosis_coverage", "diagnosis_position_depth", "diagnosis_summary",
                            "diagnosis_group_gain", "diagnosis_group_pairs", "diagnosis_source_code_summary",
                            "diagnosis_source_code_detail")),
            new Section("findings", "Findings for Analysis",
                    "Four directions connect the descriptive evidence to the next readmission analysis.",
                    List.of(), List.of(), List.of("eda_findings", "eda_analysis_directions"))
    );

    static final Map<String, String> DIRECTION_LEADS = Map.of(
            "Cohort composition and outcome coverage", "Cohort selection",
            "Prior service use and admission context", "Prior service use",
            "Laboratory recording and treatment documentation", "Laboratory coverage by admission type",
            "Diagnosis burden and coding coverage", "Diabetes diagnosis group coverage");

    private EdaReportContent() {}
}
