"""Validate the Analysis grouping rules before they are applied."""

UNKNOWN_HISTORY = "unknown"
UNKNOWN_RECORDING = "unknown"
MISSING_STAY = "missing"
OUTSIDE_STAY_RANGE = "outside_configured_range"

RECORDING_LABELS = {
    (False, False): "neither",
    (True, False): "a1c_only",
    (False, True): "glucose_only",
    (True, True): "both",
}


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


def validate_recording_groups(clinical: dict) -> None:
    """Require the four named recording groups and the neither reference."""
    error = "recording_groups must define each of the four boolean combinations exactly once."
    remaining = set(RECORDING_LABELS)
    for group in clinical["recording_groups"]:
        pair = (group.get("a1c_recorded"), group.get("glucose_recorded"))
        if any(type(status) is not bool for status in pair) or pair not in remaining:
            raise ValueError(error)
        remaining.remove(pair)
        if group.get("label") != RECORDING_LABELS[pair]:
            raise ValueError(f"recording_groups label for {pair} must be {RECORDING_LABELS[pair]}.")
    if remaining:
        raise ValueError(error)
    if clinical.get("recording_reference_group") != "neither":
        raise ValueError("recording_reference_group must be neither.")


def validate_stay_groups(intervals: list[dict]) -> None:
    """Validate inclusive integer stay intervals and their displayed labels."""
    error = "Configured stay intervals must have valid integer bounds and must not overlap."
    bounds = [(entry["minimum"], entry["maximum"]) for entry in intervals]
    if not bounds or any(
        type(lower) is not int or type(upper) is not int or lower < 0 or upper < lower
        for lower, upper in bounds
    ):
        raise ValueError(error)
    ordered = sorted(bounds)
    if any(left[1] >= right[0] for left, right in zip(ordered, ordered[1:])):
        raise ValueError(error)

    labels = {MISSING_STAY, OUTSIDE_STAY_RANGE}
    for interval in intervals:
        label = interval.get("label")
        if not isinstance(label, str) or label in labels:
            raise ValueError("stay_groups must use distinct labels other than missing and outside_configured_range.")
        labels.add(label)
    for interval, (lower, upper) in zip(intervals, bounds, strict=True):
        expected = str(lower) if lower == upper else f"{lower}-{upper}"
        if interval["label"] != expected:
            raise ValueError(f"stay_groups label must match its bounds: {expected}.")
