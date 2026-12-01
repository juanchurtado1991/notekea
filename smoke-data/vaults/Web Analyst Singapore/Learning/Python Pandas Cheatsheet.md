# Pandas Cheatsheet

- df.groupby("segment")["pd"].mean()
- pd.merge(a, b, on="account_id", how="left", validate="one_to_one")
- df.assign(...) to keep chains readable.
- Use category dtype for low-cardinality strings; saves memory.
