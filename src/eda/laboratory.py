"""Classify laboratory result recording consistently across EDA tables."""

import pandas as pd


LAB_LEVELS = {
    "A1Cresult": ("Norm", ">7", ">8", "None"),
    "max_glu_serum": ("Norm", ">200", ">300", "None"),
}
LAB_COLUMNS = tuple(LAB_LEVELS)


def laboratory_result_recorded(
    values: pd.Series, column: str, *, levels: tuple[str, ...] | None = None, no_result: str = "None",
) -> pd.Series:
    """Return True for a valid result, False for literal None, and missing for unknowns."""
    domain = LAB_LEVELS[column] if levels is None else (*levels, no_result)
    return values.ne(no_result).astype("boolean").where(values.isin(domain))
