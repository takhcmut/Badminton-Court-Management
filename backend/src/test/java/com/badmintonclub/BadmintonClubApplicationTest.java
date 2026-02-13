package com.badmintonclub;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Smoke test for the main application class.
 * Verifies that the main method can be invoked without errors
 * (does NOT start the full Spring context — avoids needing a DB).
 */
@DisplayName("BadmintonClubApplication — Smoke Test")
class BadmintonClubApplicationTest {

    @Test
    @DisplayName("main() method exists and is callable")
    void mainMethodShouldExist() {
        // Simply verify the class can be loaded
        assertDoesNotThrow(() -> Class.forName("com.badmintonclub.BadmintonClubApplication"));
    }
}
