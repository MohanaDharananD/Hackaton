package com.retail.ordering;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test that verifies the Spring application context loads successfully.
 *
 * <p>Run with: {@code mvn test}</p>
 *
 * <p>For integration tests that require a real MongoDB connection, start a
 * local Mongo instance or use Testcontainers with the {@code integration}
 * profile.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class ApplicationTest {

    @Test
    void contextLoads() {
        // If no exception is thrown, the context loads correctly.
    }
}
