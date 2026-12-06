package com.joysistvi.s07.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S07 Multiplication Tables Test Suite")
public class MultiplicationTables_ActivityTest extends ConsoleTestBase {

    private String runScannerActivity(String input) {
        provideInput(input);
        MultiplicationTableScanner_Activity.main(new String[]{});
        return getOutput();
    }

    private String runNestedActivity() {
        MultiplicationTablesNested_Activity.main(new String[]{});
        return getOutput();
    }

    private void assertMultiplicationRow(String output, int number, int multiplier) {
        int product = number * multiplier;

        String expectedRow = number + "\\s*x\\s*" + multiplier
                + "\\s*=\\s*" + product;

        assertTrue(
                output.matches("(?s).*\\b" + expectedRow + "\\b.*"),
                "Expected multiplication row: " + number + " x " + multiplier + " = " + product
        );
    }

    @Test
    @DisplayName("Scanner activity displays all multiples for the selected number")
    void testScannerSelectedTable() {
        String output = runScannerActivity("5\n0\n");

        for (int multiplier = 1; multiplier <= 10; multiplier++) {
            assertMultiplicationRow(output, 5, multiplier);
        }
    }

    @Test
    @DisplayName("Scanner activity labels the selected table")
    void testScannerTableHeading() {
        String output = runScannerActivity("5\n0\n");

        assertTrue(
                output.toLowerCase().contains("multiplication table")
                        && output.contains("5"),
                "Output should identify the multiplication table for the selected number 5."
        );
    }

    @Test
    @DisplayName("Nested-loop activity displays tables 1 through 10")
    void testNestedTables() {
        String output = runNestedActivity();

        for (int number = 1; number <= 10; number++) {
            for (int multiplier = 1; multiplier <= 10; multiplier++) {
                assertMultiplicationRow(output, number, multiplier);
            }
        }
    }

    @Test
    @DisplayName("Nested-loop activity labels the tables")
    void testNestedTableHeadings() {
        String output = runNestedActivity();

        for (int number = 1; number <= 10; number++) {
            assertTrue(
                    output.toLowerCase().contains("multiplication table of " + number),
                    "Output should include a heading for the multiplication table of " + number + "."
            );
        }
    }
}