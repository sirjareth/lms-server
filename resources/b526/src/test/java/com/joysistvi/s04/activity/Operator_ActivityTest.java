package com.joysistvi.s04.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Operator_Activity Test Suite")
public class Operator_ActivityTest extends ConsoleTestBase {

    private String runActivity() {
        Operator_Activity.main(new String[]{});
        return getOutput();
    }

    private String findLine(String output, LineMatcher matcher) {
        for (String line : output.split("\\R")) {
            if (matcher.matches(line)) {
                return line;
            }
        }
        return null;
    }

    private boolean hasBoolean(String line) {
        return line != null
                && Pattern.compile("(?i)\\b(true|false)\\b").matcher(line).find();
    }

    private Boolean readBoolean(String line) {
        if (line == null) return null;

        Matcher matcher = Pattern.compile("(?i)\\b(true|false)\\b").matcher(line);
        if (matcher.find()) {
            return Boolean.parseBoolean(matcher.group(1));
        }

        String text = line.toLowerCase(Locale.ROOT);

        if (text.contains("not allowed")
                || text.contains("denied")
                || text.contains("cannot enter")
                || text.contains("can't enter")
                || text.contains("not permitted")) {
            return false;
        }

        if (text.contains("allowed")
                || text.contains("access granted")
                || text.contains("permitted to enter")) {
            return true;
        }

        if (text.contains("no classes")
                || text.contains("class suspended")
                || text.contains("classes suspended")) {
            return true;
        }

        if (text.contains("classes are in session")
                || text.contains("classes will continue")
                || text.contains("classes are held")
                || text.contains("classes are scheduled")
                || text.contains("class is not suspended")) {
            return false;
        }

        return null;
    }

    private Integer readLastInteger(String line) {
        if (line == null) return null;

        Matcher matcher = Pattern.compile("-?\\d+").matcher(line);
        Integer value = null;

        while (matcher.find()) {
            value = Integer.parseInt(matcher.group());
        }

        return value;
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private String findInputLine(String output, String label) {
        String expected = normalize(label);

        return findLine(output, line -> {
            String normalizedLine = normalize(line);
            return normalizedLine.contains(expected) && hasBoolean(line);
        });
    }

    private String findScoreLine(String output) {
        return findLine(output, line -> {
            String normalizedLine = normalize(line);
            return (normalizedLine.contains("studentscore")
                    || normalizedLine.matches("^score[-+]?\\d+.*"))
                    && readLastInteger(line) != null;
        });
    }

    private boolean hasPassOrFail(String line) {
        if (line == null) return false;
        String text = line.toLowerCase(Locale.ROOT);

        return Pattern.compile("\\b(passed|pass|failed|fail)\\b")
                .matcher(text)
                .find();
    }

    private Boolean readPassOrFail(String line) {
        if (line == null) return null;
        String text = line.toLowerCase(Locale.ROOT);

        if (Pattern.compile("\\b(failed|fail)\\b").matcher(text).find()) return false;
        if (Pattern.compile("\\b(passed|pass)\\b").matcher(text).find()) return true;

        return null;
    }

    @Test
    @DisplayName("Activity prints output")
    void testOutputIsNotEmpty() {
        assertFalse(
                runActivity().trim().isEmpty(),
                "Activity output is empty. Print the results of the four evaluations."
        );
    }

    @Test
    @DisplayName("Displays the event-entry result and applies the AND logic")
    void testEventEntryAndLogic() {
        String output = runActivity();

        String resultLine = findLine(output, line -> {
            String text = line.toLowerCase(Locale.ROOT);
            boolean refersToEvent = text.contains("event")
                    || text.contains("access")
                    || text.contains("entry");
            boolean hasOutcome = readBoolean(line) != null;

            return refersToEvent && hasOutcome;
        });

        assertNotNull(
                resultLine,
                "Event-entry result is missing. Display true/false or a readable result such as 'Allowed to enter event' or 'Not allowed to enter event'."
        );

        String ageLine = findLine(output, line ->
                Pattern.compile("(?i)\\bage\\s*[:=]?\\s*-?\\d+").matcher(line).find());
        String idLine = findInputLine(output, "valid id");

        Integer age = readLastInteger(ageLine);
        Boolean hasValidId = readBoolean(idLine);

        // Kapag ipinakita ang inputs, ikumpara ang result sa age >= 18 && valid ID.
        if (age != null && hasValidId != null) {
            Boolean actualResult = readBoolean(resultLine);
            assertNotNull(actualResult, "Could not interpret the event-entry result.");

            boolean expectedResult = age >= 18 && hasValidId;
            assertEquals(
                    expectedResult,
                    actualResult,
                    "Event-entry logic is incorrect. A person is allowed only when age is at least 18 and the ID is valid."
            );
        }
    }

    @Test
    @DisplayName("Displays the class-suspension result and applies the OR logic")
    void testClassSuspensionOrLogic() {
        String output = runActivity();

        String resultLine = findLine(output, line -> {
            String text = line.toLowerCase(Locale.ROOT);
            boolean refersToClassResult = text.contains("no classes")
                    || text.contains("class status")
                    || text.contains("class suspension")
                    || text.contains("suspension")
                    || text.contains("classes are in session")
                    || text.contains("classes will continue");
            return refersToClassResult && readBoolean(line) != null;
        });

        assertNotNull(
                resultLine,
                "Class-suspension result is missing. Display true/false or a readable result such as 'No classes today' or 'Classes are in session'."
        );

        String weekendLine = findInputLine(output, "weekend");
        String holidayLine = findInputLine(output, "holiday");

        Boolean isWeekend = readBoolean(weekendLine);
        Boolean isHoliday = readBoolean(holidayLine);

        // Kapag ipinakita ang inputs, ikumpara ang result sa weekend || holiday.
        if (isWeekend != null && isHoliday != null) {
            Boolean actualResult = readBoolean(resultLine);
            assertNotNull(actualResult, "Could not interpret the class-suspension result.");

            boolean expectedResult = isWeekend || isHoliday;
            assertEquals(
                    expectedResult,
                    actualResult,
                    "Class-suspension logic is incorrect. There are no classes when it is a weekend or a holiday."
            );
        }
    }

    @Test
    @DisplayName("Displays the pass/fail result and applies the score condition")
    void testPassFailEvaluation() {
        String output = runActivity();

        String resultLine = findLine(output, line -> {
            String text = line.toLowerCase(Locale.ROOT);
            boolean refersToGrade = text.contains("exam result")
                    || text.contains("final remark")
                    || text.contains("grade status")
                    || text.contains("pass/fail");
            return refersToGrade && hasPassOrFail(line);
        });

        assertNotNull(
                resultLine,
                "Pass/fail result is missing. Display a labeled result such as 'Exam Result: Passed' or 'Final Remark: Failed'."
        );

        String scoreLine = findScoreLine(output);
        Integer score = readLastInteger(scoreLine);

        // Kapag ipinakita ang score, tiyaking Passed ito kung score >= 75.
        if (score != null) {
            Boolean actualResult = readPassOrFail(resultLine);
            assertNotNull(actualResult, "Could not interpret the student's pass/fail result.");

            assertEquals(
                    score >= 75,
                    actualResult,
                    "Pass/fail logic is incorrect. A score of 75 or above should be Passed; below 75 should be Failed."
            );
        }
    }

    @Test
    @DisplayName("Displays the larger-number result and compares the inputs")
    void testLargerNumberComparison() {
        String output = runActivity();

        String resultLine = findLine(output, line -> {
            String text = line.toLowerCase(Locale.ROOT);
            return (text.contains("larger number")
                    || text.contains("largest number")
                    || text.contains("greater number"))
                    && readLastInteger(line) != null;
        });

        assertNotNull(
                resultLine,
                "Larger-number result is missing. Display a labeled larger number and its value."
        );

        String firstNumberLine = findLine(output, line ->
                normalize(line).contains("firstnumber") && readLastInteger(line) != null);
        String secondNumberLine = findLine(output, line ->
                normalize(line).contains("secondnumber") && readLastInteger(line) != null);

        Integer firstNumber = readLastInteger(firstNumberLine);
        Integer secondNumber = readLastInteger(secondNumberLine);

        // Kapag ipinakita ang inputs, tiyaking ang output ay max(num, num2).
        if (firstNumber != null && secondNumber != null) {
            Integer actualLargerNumber = readLastInteger(resultLine);
            assertNotNull(actualLargerNumber, "Larger-number result must include a number.");

            assertEquals(
                    Math.max(firstNumber, secondNumber),
                    actualLargerNumber,
                    "Larger-number comparison is incorrect for the displayed input values."
            );
        }
    }

    @FunctionalInterface
    private interface LineMatcher {
        boolean matches(String line);
    }
}