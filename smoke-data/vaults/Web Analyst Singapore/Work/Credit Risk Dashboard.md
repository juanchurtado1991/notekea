# Credit Risk Dashboard

The dashboard for the retail credit team is built with Plotly Dash on top of a Postgres mart.

- Refreshed every Monday at 7am by an Airflow job.
- Main views: delinquency by vintage, roll rates, early-warning list.
- Owner: me. Backup: Mei Xin.
- Known issue: the vintage chart is slow when more than 36 months are selected.
