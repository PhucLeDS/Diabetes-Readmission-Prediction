"""Validate the Analysis grouping rules before they are applied."""

from itertools import product


UNKNOWN_HISTORY = "unknown"
UNKNOWN_RECORDING = "unknown"


def validate_history_reference(service: dict) -> None:
    """Require the zero-visit group as the reference for history comparisons."""
    no_visits = "no_recorded_prior_visits"
    groups = service["comparison_groups"]
    if not groups or groups[0] != no_visits or service.get("reference_group") != no_visits:
        raise ValueError(
            "prior_service_use.reference_group must be no_recorded_prior_visits, "
            "the first comparison group."
        )


def validate_inpatient_groups(intervals: list[dict]) -> None:
    """Require a complete, nonoverlapping partition of nonnegative integers."""
    error = "inpatient_groups must cover every nonnegative integer exactly once."
    labels = set()
    for interval in intervals:
        label = interval["label"]
        lower, upper = interval["minimum"], interval["maximum"]
        if type(lower) is not int or (upper is not None and (type(upper) is not int or upper < lower)):
            raise ValueError(error)
        if not isinstance(label, str) or not label.strip() or label == UNKNOWN_HISTORY or label in labels:
            raise ValueError("inpatient_groups must use distinct labels other than unknown.")
        labels.add(label)

    next_lower = 0
    for interval in sorted(intervals, key=lambda entry: entry["minimum"]):
        if interval["minimum"] != next_lower:
            raise ValueError(error)
        upper = interval["maximum"]
        next_lower = None if upper is None else upper + 1
    if next_lower is not None:
        raise ValueError(error)


def validate_recording_groups(groups: list[dict]) -> None:
    """Require one recording group for each pair of known test statuses."""
    expected = set(product((False, True), repeat=2))
    labels = set()
    for group in groups:
        pair = (group.get("a1c_recorded"), group.get("glucose_recorded"))
        if any(type(status) is not bool for status in pair) or pair not in expected:
            raise ValueError("recording_groups must define each of the four boolean combinations exactly once.")
        expected.remove(pair)
        label = group.get("label")
        if not isinstance(label, str) or not label.strip() or label == UNKNOWN_RECORDING or label in labels:
            raise ValueError("recording_groups must use distinct labels other than unknown.")
        labels.add(label)
    if expected:
        raise ValueError("recording_groups must define each of the four boolean combinations exactly once.")
