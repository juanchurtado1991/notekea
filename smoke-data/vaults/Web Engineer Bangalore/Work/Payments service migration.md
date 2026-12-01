# Payments service migration
Moving the old Java 8 payments service to Kotlin + Spring Boot 3.
- Phase 1: read-only endpoints, done.
- Phase 2: refunds API, in progress, I own the idempotency keys.
- Phase 3: cut over the UPI callbacks, after Diwali freeze is lifted.
Risk: the legacy cron that reconciles settlements at 2 am.
