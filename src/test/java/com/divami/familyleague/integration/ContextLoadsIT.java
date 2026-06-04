package com.divami.familyleague.integration;

import org.junit.jupiter.api.Test;

/** Smoke test: the full application context loads against a real Postgres (Flyway migrations apply). */
class ContextLoadsIT extends AbstractPostgresIT {

    @Test
    void contextLoads() {
    }
}
