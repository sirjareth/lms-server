package com.joysistvi.s04.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Operator_Activity Test Suite")
public class Operator_ActivityTest extends ConsoleTestBase {

    @Test
    @DisplayName("[Item 2] Logical AND (&&) - Event entry evaluation output")
    void testItem2LogicalAndEventEntry() {
        Operator_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 2]: Console output should not be empty.");

        String lowerOutput = output.toLowerCase();
        boolean hasEventKeyword = lowerOutput.contains("event")
                || lowerOutput.contains("allowed")
                || lowerOutput.contains("enter")
                || lowerOutput.contains("access");

        assertTrue(
                hasEventKeyword,
                "Failure [Item 2]: Event entry check result (using && operator) was not found in the output."
        );
    }

    @Test
    @DisplayName("[Item 3] Logical OR (||) - Class suspension evaluation output")
    void testItem3LogicalOrClassSuspension() {
        Operator_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 3]: Console output should not be empty.");

        String lowerOutput = output.toLowerCase();
        boolean hasClassKeyword = lowerOutput.contains("class")
                || lowerOutput.contains("classes")
                || lowerOutput.contains("weekend")
                || lowerOutput.contains("holiday")
                || lowerOutput.contains("suspension");

        assertTrue(
                hasClassKeyword,
                "Failure [Item 3]: Class suspension check result (using || operator) was not found in the output."
        );
    }

    @Test
    @DisplayName("[Item 4] Ternary (? :) - Pass or Fail evaluation output")
    void testItem4TernaryPassOrFail() {
        Operator_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 4]: Console output should not be empty.");

        String lowerOutput = output.toLowerCase();
        boolean hasPassFailResult = lowerOutput.contains("passed")
                || lowerOutput.contains("failed")
                || lowerOutput.contains("pass")
                || lowerOutput.contains("fail")
                || lowerOutput.contains("remark")
                || lowerOutput.contains("result");

        assertTrue(
                hasPassFailResult,
                "Failure [Item 4]: Pass/Fail evaluation result (using ternary operator ? :) was not found in the output."
        );
    }

    @Test
    @DisplayName("[Item 5] Ternary (? :) - Larger number comparison output")
    void testItem5TernaryLargerNumber() {
        Operator_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 5]: Console output should not be empty.");

        String lowerOutput = output.toLowerCase();
        boolean hasLargerNumberResult = lowerOutput.contains("larger")
                || lowerOutput.contains("largest")
                || lowerOutput.contains("greater")
                || lowerOutput.contains("number")
                || output.matches(".*\\b\\d+\\b.*");

        assertTrue(
                hasLargerNumberResult,
                "Failure [Item 5]: Larger number comparison result (using ternary operator ? :) was not found in the output."
        );
    }

    @Test
    @DisplayName("[Item 6] Complete Output Display - All four evaluations printed clearly")
    void testItem6CompleteOutputDisplay() {
        Operator_Activity.main(new String[]{});

        String output = getOutput();
        assertFalse(output.isEmpty(), "Failure [Item 6]: Console output should not be empty.");

        long nonEmptyLines = output.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .count();

        assertTrue(
                nonEmptyLines >= 4,
                "Failure [Item 6]: Expected at least 4 printed lines showing the results of all four evaluations, but found " + nonEmptyLines + "."
        );
    }
}