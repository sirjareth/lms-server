package com.joysistvi.s05.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AgeCategorizer_Activity Test Suite")
public class AgeCategorizer_ActivityTest extends ConsoleTestBase {
    private static final Pattern AGE_CATEGORY_PATTERN = Pattern.compile(
            "(?is)age\\s*[:=]\\s*(-?\\d+).*?category\\s*[:=]\\s*(invalid age|young adult|baby|child|teenager|adult|senior)"
    );
    private static final List<String> CATEGORIES = Arrays.asList(
            "baby", "child", "teenager", "young adult", "adult", "senior", "invalid age"
    );

    @Test
    @DisplayName("Program displays output")
    void testOutputIsNotEmpty() {
        String output = runActivity();
        assertFalse(output.trim().isEmpty(), "Activity output should not be empty.");
    }

    @Test
    @DisplayName("Program displays an age or an invalid-age message")
    void testAgeInformationIsDisplayed() {
        String output = runActivity().toLowerCase();
        assertTrue(
                Pattern.compile("(?im)^\\s*age\\s*[:=]\\s*-?\\d+").matcher(output).find()
                        || output.contains("invalid age"),
                "Print an age value or the Invalid Age message."
        );
    }

    @Test
    @DisplayName("Program displays a category label or an invalid-age message")
    void testCategoryInformationIsDisplayed() {
        String output = runActivity().toLowerCase();
        assertTrue(
                Pattern.compile("(?im)^\\s*category\\s*[:=]").matcher(output).find()
                        || output.contains("invalid age"),
                "Print the Category label or the Invalid Age message."
        );
    }

    @Test
    @DisplayName("Program displays a recognized age category")
    void testRecognizedResultIsDisplayed() {
        String output = runActivity().toLowerCase();
        assertTrue(
                CATEGORIES.stream().anyMatch(output::contains),
                "Output should include a recognized age category or Invalid Age."
        );
    }

    @Test
    @DisplayName("Printed ages use numeric values")
    void testAgeValuesAreNumeric() {
        String output = runActivity();
        Matcher matcher = Pattern.compile("(?im)^\\s*age\\s*[:=]\\s*(-?\\d+)\\s*$").matcher(output);
        boolean foundAge = matcher.find();
        assertTrue(foundAge || output.toLowerCase().contains("invalid age"),
                "Print an age as a number or display Invalid Age.");
    }

    @Test
    @DisplayName("Printed category labels use supported values")
    void testCategoryValuesAreRecognized() {
        String output = runActivity().toLowerCase();
        Matcher matcher = Pattern.compile("(?im)^\\s*category\\s*[:=]\\s*(.*?)\\s*$").matcher(output);
        int categoryCount = 0;
        while (matcher.find()) {
            String category = matcher.group(1).trim();
            assertTrue(CATEGORIES.contains(category), "Unrecognized category: " + category);
            categoryCount++;
        }
        assertTrue(categoryCount > 0 || output.contains("invalid age"),
                "Print a supported category or Invalid Age.");
    }

    @Test
    @DisplayName("Age validation agrees with the valid range")
    void testAgeRangeValidation() {
        String output = runActivity();
        List<AgeCategory> results = parseResults(output);
        if (results.isEmpty()) {
            assertTrue(output.toLowerCase().contains("invalid age"),
                    "Out-of-range ages should display Invalid Age.");
            return;
        }

        for (AgeCategory result : results) {
            boolean inRange = result.age >= 0 && result.age <= 100;
            assertEquals(!inRange, result.category.equals("invalid age"),
                    "Age " + result.age + " should be " + (inRange ? "valid" : "invalid") + ".");
        }
    }

    @Test
    @DisplayName("Each printed age has its matching category")
    void testAgeCategoryMapping() {
        String output = runActivity();
        List<AgeCategory> results = parseResults(output);
        if (results.isEmpty()) {
            assertTrue(output.toLowerCase().contains("invalid age"),
                    "Print an age/category pair or the Invalid Age message.");
            return;
        }

        for (AgeCategory result : results) {
            assertEquals(expectedCategory(result.age), result.category,
                    "Incorrect category displayed for age " + result.age + ".");
        }
    }

    private String runActivity() {
        AgeCategorizer_Activity.main(new String[]{});
        return getOutput();
    }

    private List<AgeCategory> parseResults(String output) {
        List<AgeCategory> results = new ArrayList<>();
        Matcher matcher = AGE_CATEGORY_PATTERN.matcher(output);
        while (matcher.find()) {
            results.add(new AgeCategory(
                    Integer.parseInt(matcher.group(1)),
                    matcher.group(2).trim().toLowerCase()
            ));
        }
        return results;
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

    private static class AgeCategory {
        private final int age;
        private final String category;

        private AgeCategory(int age, String category) {
            this.age = age;
            this.category = category;
        }
    }
}