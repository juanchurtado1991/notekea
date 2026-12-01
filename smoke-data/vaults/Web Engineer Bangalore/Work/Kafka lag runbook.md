# Kafka lag runbook
1. Check consumer group lag in the dashboard.
2. If lag grows on one partition only, look for a poison message.
3. Scale consumers only up to the number of partitions.
4. Write the incident in the postmortem folder.
