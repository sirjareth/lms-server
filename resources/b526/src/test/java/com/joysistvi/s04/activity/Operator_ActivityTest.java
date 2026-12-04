package com.joysistvi.s04.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Operator_Activity Test Suite")
public class Operator_ActivityTest extends ConsoleTestBase {

    private String runActivity() {
        Operator_Activity.main(new String[]{});
        return getOutput();
    }

    private String findLine(String output, String... keywords) {
        for (String line : output.split("\\R")) {
            String lowerLine = line.toLowerCase(Locale.ROOT);

            for (String keyword : keywords) {
                if (lowerLine.contains(keyword.toLowerCase(Locale.ROOT))) {
                    return line;
                }
            }
        }
        return null;
    }

    private Boolean findBoolean(String text) {
        Matcher matcher = Pattern.compile("(?i)\\b(true|false)\\b").matcher(text);
        Boolean result = null;

        while (matcher.find()) {
            result = Boolean.parseBoolean(matcher.group(1));
        }

        return result;
    }

    private Integer findInteger(String text) {
        Matcher matcher = Pattern.compile("-?\\d+").matcher(text);
        Integer result = null;

        while (matcher.find()) {
            try {
                result = Integer.parseInt(matcher.group());
            } catch (NumberFormatException ignored) {
                // Continue in case a later number on the line is valid.
            }
        }

        return result;
    }

    private void assertBooleanResult(
            String output,
            String itemName,
            String expectedResultLineMessage,
            String[] resultKeywords,
            String[] inputOneKeywords,
            String[] inputTwoKeywords,
            boolean useAnd
    ) {
        String resultLine = findLine(output, resultKeywords);

        assertTrue(
                resultLine != null,
                expectedResultLineMessage
        );

        Boolean displayedResult = findBoolean(resultLine);

        assertTrue(
                displayedResult != null,
                itemName + " result must clearly show true or false."
        );

        String firstInputLine = findLine(output, inputOneKeywords);
        String secondInputLine = findLine(output, inputTwoKeywords);

        // Kapag ipinakita ang inputs, i-check ang result laban sa AND/OR logic.
        if (firstInputLine != null && secondInputLine != null) {
            Boolean firstBoolean = findBoolean(firstInputLine);
            Boolean secondBoolean = findBoolean(secondInputLine);

            if (itemName.equals("Event entry")) {
                Integer age = findInteger(firstInputLine);
                Boolean hasValidId = findBoolean(secondInputLine);

                if (age != null && hasValidId != null) {
                    boolean expected = age >= 18 && hasValidId;
                    assertTrue(
                            displayedResult == expected,
                            "Event entry result is incorrect: expected "
                                    + expected + " for age " + age
                                    + " and valid ID " + hasValidId + "."
                    );
                }
            } else if (firstBoolean != null && secondBoolean != null) {
                boolean expected = useAnd
                        ? firstBoolean && secondBoolean
                        : firstBoolean || secondBoolean;

                assertTrue(
                        displayedResult == expected,
                        itemName + " result is incorrect for the displayed input values."
                );
            }
        }
    }

    @Test
    @DisplayName("Activity prints output")
    void testOutputIsNotEmpty() {
        assertFalse(
                runActivity().trim().isEmpty(),
                "Activity output is empty. Print the results of all four evaluations."
        );
    }

    @Test
    @DisplayName("Checks event entry using the AND condition")
    void testEventEntryAndLogic() {
        String output = runActivity();

        assertBooleanResult(
                output,
                "Event entry",
                "Event entry result is missing. Display a labeled true/false result for the event access check.",
                new String[]{"event", "access", "allowed", "enter"},
                new String[]{"age"},
                new String[]{"valid id", "validid", "has valid"},
                true
        );
    }

    @Test
    @DisplayName("Checks class suspension using the OR condition")
    void testClassSuspensionOrLogic() {
        String output = runActivity();

        assertBooleanResult(
                output,
                "Class suspension",
                "Class suspension result is missing. Display a labeled true/false result for the class schedule check.",
                new String[]{"no classes", "class status", "suspension"},
                new String[]{"weekend"},
                new String[]{"holiday"},
                false
        );
    }

    @Test
    @DisplayName("Displays the pass or fail evaluation")
    void testPassFailEvaluation() {
        String output = runActivity();
        String resultLine = findLine(output, "exam result", "final remark", "pass/fail", "grade status");

        assertTrue(
                resultLine != null,
                "Pass/fail result is missing. Display a labeled exam result or final remark."
        );

        String lowerLine = resultLine.toLowerCase(Locale.ROOT);
        boolean hasPassOrFail = lowerLine.contains("passed")
                || lowerLine.contains("failed")
                || Pattern.compile("\\bpass\\b").matcher(lowerLine).find()
                || Pattern.compile("\\bfail\\b").matcher(lowerLine).find();

        assertTrue(
                hasPassOrFail,
                "Pass/fail result must clearly say Passed or Failed."
        );

        String scoreLine = findLine(output, "student score", "score");
        if (scoreLine != null) {
            Integer score = findInteger(scoreLine);
            if (score != null) {
                boolean shouldPass = score >= 75;
                boolean displayedAsPassed = lowerLine.contains("passed")
                        || Pattern.compile("\\bpass\\b").matcher(lowerLine).find();

                assertTrue(
                        displayedAsPassed == shouldPass,
                        "Exam result is incorrect: score " + score
                                + " should be " + (shouldPass ? "Passed" : "Failed") + "."
                );
            }
        }
    }

    @Test
    @DisplayName("Displays the larger number result")
    void testLargerNumberComparison() {
        String output = runActivity();
        String resultLine = findLine(output, "larger number", "larger", "greater number");

        assertTrue(
                resultLine != null,
                "Larger-number result is missing. Display a labeled Larger Number result."
        );

        Integer displayedLargerNumber = findInteger(resultLine);

        assertTrue(
                displayedLargerNumber != null,
                "Larger Number line must include the resulting number."
        );

        String firstNumberLine = findLine(output, "first number", "num :");
        String secondNumberLine = findLine(output, "second number", "num2");

        if (firstNumberLine != null && secondNumberLine != null) {
            Integer firstNumber = findInteger(firstNumberLine);
            Integer secondNumber = findInteger(secondNumberLine);

            if (firstNumber != null && secondNumber != null) {
                int expected = Math.max(firstNumber, secondNumber);

                assertTrue(
                        displayedLargerNumber == expected,
                        "Larger-number comparison is incorrect: expected "
                                + expected + " but found " + displayedLargerNumber + "."
                );
            }
        }
    }
}