package com.badmintonclub.common.rule;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link RuleEngine}.
 *
 * The RuleEngine is a core component that sequentially evaluates a list of
 * {@link Rule}s against a context object and short-circuits on the first failure.
 *
 * Test categories:
 *  1. All rules pass → ValidationResult.ok()
 *  2. First rule fails → returns that failure immediately
 *  3. Middle/last rule fails → correct error propagation
 *  4. Empty rule list → ok
 *  5. Single rule scenarios
 *  6. Short-circuit verification (rules after failure are NOT evaluated)
 */
@DisplayName("RuleEngine")
class RuleEngineTest {

    // Simple context object for testing
    record BookingContext(int courtId, int durationMinutes, boolean isPeak) {}

    // =========================================================
    // 1. All rules pass
    // =========================================================
    @Nested
    @DisplayName("When all rules pass")
    class AllPass {

        @Test
        @DisplayName("should return ok when single rule passes")
        void singleRulePass() {
            Rule<BookingContext> rule = ctx -> ValidationResult.ok();
            var engine = new RuleEngine<>(List.of(rule));

            var result = engine.validate(new BookingContext(1, 60, false));

            assertThat(result.isOk()).isTrue();
            assertThat(result.error()).isNull();
        }

        @Test
        @DisplayName("should return ok when multiple rules all pass")
        void multipleRulesPass() {
            Rule<BookingContext> rule1 = ctx -> ValidationResult.ok();
            Rule<BookingContext> rule2 = ctx -> ValidationResult.ok();
            Rule<BookingContext> rule3 = ctx -> ValidationResult.ok();
            var engine = new RuleEngine<>(List.of(rule1, rule2, rule3));

            var result = engine.validate(new BookingContext(1, 60, false));

            assertThat(result.isOk()).isTrue();
        }
    }

    // =========================================================
    // 2. First rule fails → short-circuit
    // =========================================================
    @Nested
    @DisplayName("When first rule fails")
    class FirstFails {

        @Test
        @DisplayName("should return failure from first rule")
        void failsImmediately() {
            Rule<BookingContext> failRule = ctx ->
                    ValidationResult.fail("INVALID_COURT", "Court does not exist");
            Rule<BookingContext> passRule = ctx -> ValidationResult.ok();

            var engine = new RuleEngine<>(List.of(failRule, passRule));
            var result = engine.validate(new BookingContext(999, 60, false));

            assertThat(result.isOk()).isFalse();
            assertThat(result.error().code()).isEqualTo("INVALID_COURT");
            assertThat(result.error().message()).isEqualTo("Court does not exist");
        }
    }

    // =========================================================
    // 3. Middle / last rule fails
    // =========================================================
    @Nested
    @DisplayName("When a non-first rule fails")
    class MiddleFails {

        @Test
        @DisplayName("should return failure from the second rule")
        void secondRuleFails() {
            Rule<BookingContext> pass = ctx -> ValidationResult.ok();
            Rule<BookingContext> fail = ctx ->
                    ValidationResult.fail("DURATION_TOO_LONG", "Max 120 minutes");
            Rule<BookingContext> pass2 = ctx -> ValidationResult.ok();

            var engine = new RuleEngine<>(List.of(pass, fail, pass2));
            var result = engine.validate(new BookingContext(1, 180, false));

            assertThat(result.isOk()).isFalse();
            assertThat(result.error().code()).isEqualTo("DURATION_TOO_LONG");
        }

        @Test
        @DisplayName("should return failure from the last rule")
        void lastRuleFails() {
            Rule<BookingContext> pass1 = ctx -> ValidationResult.ok();
            Rule<BookingContext> pass2 = ctx -> ValidationResult.ok();
            Rule<BookingContext> fail = ctx ->
                    ValidationResult.fail("PEAK_DENIED", "Peak hours booking not allowed");

            var engine = new RuleEngine<>(List.of(pass1, pass2, fail));
            var result = engine.validate(new BookingContext(1, 60, true));

            assertThat(result.isOk()).isFalse();
            assertThat(result.error().code()).isEqualTo("PEAK_DENIED");
        }
    }

    // =========================================================
    // 4. Empty rule list
    // =========================================================
    @Nested
    @DisplayName("When rule list is empty")
    class EmptyRules {

        @Test
        @DisplayName("should return ok with no rules")
        void noRules() {
            var engine = new RuleEngine<>(List.of());
            var result = engine.validate(new BookingContext(1, 60, false));

            assertThat(result.isOk()).isTrue();
        }
    }

    // =========================================================
    // 5. Short-circuit verification
    // =========================================================
    @Nested
    @DisplayName("Short-circuit behaviour")
    class ShortCircuit {

        @Test
        @DisplayName("rules after a failing rule should NOT be evaluated")
        void rulesAfterFailNotEvaluated() {
            // Use a counter to track evaluations
            int[] evalCount = {0};

            Rule<BookingContext> pass = ctx -> { evalCount[0]++; return ValidationResult.ok(); };
            Rule<BookingContext> fail = ctx -> { evalCount[0]++; return ValidationResult.fail("FAIL", "fail"); };
            Rule<BookingContext> shouldNotRun = ctx -> { evalCount[0]++; return ValidationResult.ok(); };

            var engine = new RuleEngine<>(List.of(pass, fail, shouldNotRun));
            engine.validate(new BookingContext(1, 60, false));

            // Only pass + fail should have been evaluated (2), not shouldNotRun
            assertThat(evalCount[0]).isEqualTo(2);
        }
    }

    // =========================================================
    // 6. Context-dependent rules (realistic scenario)
    // =========================================================
    @Nested
    @DisplayName("Context-dependent rules (realistic)")
    class ContextRules {

        @Test
        @DisplayName("court duration rule: reject if > 120 min")
        void durationRule() {
            Rule<BookingContext> durationRule = ctx -> {
                if (ctx.durationMinutes() > 120)
                    return ValidationResult.fail("DURATION_EXCEEDED", "Cannot book more than 120 min");
                return ValidationResult.ok();
            };

            var engine = new RuleEngine<>(List.of(durationRule));

            assertThat(engine.validate(new BookingContext(1, 60, false)).isOk()).isTrue();
            assertThat(engine.validate(new BookingContext(1, 120, false)).isOk()).isTrue();
            assertThat(engine.validate(new BookingContext(1, 121, false)).isOk()).isFalse();
        }

        @Test
        @DisplayName("peak hours rule: reject if isPeak and no membership")
        void peakRule() {
            Rule<BookingContext> peakRule = ctx -> {
                if (ctx.isPeak())
                    return ValidationResult.fail("PEAK_RESTRICTED", "Peak hours require membership");
                return ValidationResult.ok();
            };

            var engine = new RuleEngine<>(List.of(peakRule));

            assertThat(engine.validate(new BookingContext(1, 60, false)).isOk()).isTrue();
            assertThat(engine.validate(new BookingContext(1, 60, true)).isOk()).isFalse();
        }

        @Test
        @DisplayName("combined rules: both must pass")
        void combinedRules() {
            Rule<BookingContext> durationRule = ctx ->
                    ctx.durationMinutes() <= 120 ? ValidationResult.ok()
                            : ValidationResult.fail("DURATION", "Too long");

            Rule<BookingContext> peakRule = ctx ->
                    !ctx.isPeak() ? ValidationResult.ok()
                            : ValidationResult.fail("PEAK", "Peak restricted");

            var engine = new RuleEngine<>(List.of(durationRule, peakRule));

            // Both pass
            assertThat(engine.validate(new BookingContext(1, 60, false)).isOk()).isTrue();
            // Duration fails first
            assertThat(engine.validate(new BookingContext(1, 200, true)).error().code()).isEqualTo("DURATION");
            // Duration ok, peak fails
            assertThat(engine.validate(new BookingContext(1, 60, true)).error().code()).isEqualTo("PEAK");
        }
    }
}
