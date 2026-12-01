# SQL Tricks

- Use window functions for roll rates: LAG(bucket) OVER (PARTITION BY account_id ORDER BY month).
- ROW_NUMBER for dedup, RANK when ties matter.
- Always filter the partition column first in the Postgres mart.
- CTEs for readability, but check the plan: older Postgres treated them as fences.
