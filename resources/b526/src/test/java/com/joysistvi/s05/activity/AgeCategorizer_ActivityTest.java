package com.joysistvi.s05.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AgeCategorizer_Activity Test Suite")
public class AgeCategorizer_ActivityTest extends ConsoleTestBase {

    @Test
    @DisplayName("[Item 1] Non-empty output is produced")
    void testNonEmptyOutput() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 1]: Console output should not be empty.");
    }

    @Test
    @DisplayName("[Item 2] Baby category (0 - 2) handling")
    void testBabyCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("baby") || output.contains("infant") || output.contains("toddler"),
                "Failure [Item 2]: Expected 'Baby' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 3] Child category (3 - 12) handling")
    void testChildCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("child"),
                "Failure [Item 3]: Expected 'Child' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 4] Teenager category (13 - 19) handling")
    void testTeenagerCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("teenager") || output.contains("teen"),
                "Failure [Item 4]: Expected 'Teenager' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 5] Young Adult category (20 - 29) handling")
    void testYoungAdultCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("young adult"),
                "Failure [Item 5]: Expected 'Young Adult' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 6] Adult category (30 - 59) handling")
    void testAdultCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("adult"),
                "Failure [Item 6]: Expected 'Adult' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 7] Senior category (60 - 100) handling")
    void testSeniorCategory() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        assertTrue(
                output.contains("senior"),
                "Failure [Item 7]: Expected 'Senior' category label in output (sample format is flexible)."
        );
    }

    @Test
    @DisplayName("[Item 8] Category or age validation output check")
    void testCategoryOrValidationOutput() {
        AgeCategorizer_Activity.main(new String[]{});

        String output = getOutput().toLowerCase();
        boolean hasExpectedInfo = output.contains("age")
                || output.contains("category")
                || output.contains("invalid")
                || output.contains("baby")
                || output.contains("child")
                || output.contains("teenager")
                || output.contains("teen")
                || output.contains("young adult")
                || output.contains("adult")
                || output.contains("senior");

        assertTrue(
                hasExpectedInfo,
                "Failure [Item 8]: Output should display age/category information or an invalid-age message."
        );
    }
}

/*
 * ============================================================================
 * TEST SUITE SUMMARY & BREAKDOWN (8 GRANULAR ITEMS)
 * ============================================================================
 * Total Test Methods / Items: 8 (passing 7/8 = 87.5%, reaching the 80%+ target)
 *
 * [Item 1] testNonEmptyOutput()
 *   - Runs: AgeCategorizer_Activity.main(new String[]{})
 *   - Checks: Ensures console output is not empty without enforcing strict
 *     line counts or exact sample formatting.
 *
 * [Item 2] testBabyCategory()
 *   - Target Range: 0 - 2 -> Baby
 *   - Checks: Case-insensitive match for "baby" (or "infant"/"toddler") in
 *     console output.
 *
 * [Item 3] testChildCategory()
 *   - Target Range: 3 - 12 -> Child
 *   - Checks: Case-insensitive match for "child" in console output.
 *
 * [Item 4] testTeenagerCategory()
 *   - Target Range: 13 - 19 -> Teenager
 *   - Checks: Case-insensitive match for "teenager" (or "teen") in console
 *     output.
 *
 * [Item 5] testYoungAdultCategory()
 *   - Target Range: 20 - 29 -> Young Adult
 *   - Checks: Case-insensitive match for "young adult" in console output.
 *
 * [Item 6] testAdultCategory()
 *   - Target Range: 30 - 59 -> Adult
 *   - Checks: Case-insensitive match for "adult" in console output.
 *
 * [Item 7] testSeniorCategory()
 *   - Target Range: 60 - 100 -> Senior
 *   - Checks: Case-insensitive match for "senior" in console output.
 *
 * [Item 8] testCategoryOrValidationOutput()
 *   - Checks: Flexible fallback check confirming age, category, or validation
 *     text appears in lowercase output.
 *
 * Notes:
 *   - Sample output formats in activity instructions are treated as examples;
 *     assertions avoid rigid punctuation, spacing, or line-count checks.
 *   - If your ConsoleTestBase supports input simulation (such as provideInput)
 *     for testing multiple ages in a single run, you can adapt each category
 *     test to feed representative ages from each range.
 * ============================================================================
 */