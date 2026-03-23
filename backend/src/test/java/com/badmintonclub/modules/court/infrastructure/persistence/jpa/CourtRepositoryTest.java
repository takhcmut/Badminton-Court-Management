package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for {@link CourtRepository}.
 * 
 * DISABLED: This test requires @DataJpaTest which loads JPA context.
 * The Court entity uses PostgreSQL JSONB (@JdbcTypeCode(SqlTypes.JSON)) which
 * is incompatible with H2 even in PostgreSQL compatibility mode.
 * 
 * To enable this test, one of these solutions is needed:
 * 1. Use Testcontainers with a real PostgreSQL database
 * 2. Modify entity to use a different JSON mapping strategy for tests
 * 3. Create a test-specific entity configuration
 * 
 * See notes.swp for documented testing pitfalls.
 */
@Disabled("PostgreSQL JSONB mapping incompatible with H2 - requires Testcontainers or entity modifications")
@DisplayName("CourtRepository Integration Tests")
class CourtRepositoryTest {

    @Test
    void placeholderTest() {
        // This test is disabled due to PostgreSQL JSONB incompatibility with H2
        // The Court entity uses @JdbcTypeCode(SqlTypes.JSON) for amenities field
        // which requires PostgreSQL-specific features
    }
}
