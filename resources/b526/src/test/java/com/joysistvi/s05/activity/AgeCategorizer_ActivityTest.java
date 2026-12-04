package com.joysistvi.s05.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AgeCategorizer_Activity Test Suite")
public class AgeCategorizer_ActivityTest extends ConsoleTestBase {

    @Test
    @DisplayName("Program displays its result")
    void testNonEmptyOutput() {
        AgeCategorizer_Activity.main(new String[]{});
        assertFalse(getOutput().trim().isEmpty(), "Activity output should not be empty.");
    }

    @Test
    @DisplayName("Each printed age has the correct category")
    void testPrintedAgeCategories() {
        AgeCategorizer_Activity.main(new String[]{});
        String output = getOutput();
        java.util.regex.Pattern pairPattern = java.util.regex.Pattern.compile(
                "(?is)age\\s*[:=]\\s*(-?\\d+).*?category\\s*[:=]\\s*(invalid age|young adult|baby|child|teenager|adult|senior)"
        );
        java.util.regex.Matcher matcher = pairPattern.matcher(output);
        int checkedPairs = 0;

        while (matcher.find()) {
            int age = Integer.parseInt(matcher.group(1));
            String actualCategory = matcher.group(2).trim().toLowerCase();
            assertEquals(
                    expectedCategory(age),
                    actualCategory,
                    "Incorrect category displayed for age " + age + "."
            );
            checkedPairs++;
        }

        if (checkedPairs == 0) {
            assertTrue(
                    output.toLowerCase().contains("invalid age"),
                    "Print an age with its category, or display Invalid Age for an out-of-range value."
            );
        }
    }

    private String expectedCategory(int age) {
        if (age < 0 || age > 100) return "invalid age";
        if (age <= 2) return "baby";
        if (age <= 12) return "child";
        if (age <= 19) return "teenager";
        if (age <= 29) return "young adult";
        if (age <= 59) return "adult";
        return "senior";
    }
}
