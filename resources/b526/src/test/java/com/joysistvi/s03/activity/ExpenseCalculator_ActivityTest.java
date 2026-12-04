package com.joysistvi.s03.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ExpenseCalculator_Activity Test Suite")
public class ExpenseCalculator_ActivityTest extends ConsoleTestBase {

    private String runActivity() {
        ExpenseCalculator_Activity.main(new String[]{});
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

    private double getDisplayedNumber(String line) {
        if (line == null) {
            return Double.NaN;
        }

        // Tinatanggap ang values gaya ng 24,500.00 o 24500.00.
        Matcher matcher = Pattern.compile("-?\\d[\\d,]*(?:\\.\\d+)?").matcher(line);

        if (!matcher.find()) {
            return Double.NaN;
        }

        try {
            return Double.parseDouble(matcher.group().replace(",", ""));
        } catch (NumberFormatException exception) {
            return Double.NaN;
        }
    }

    private void assertDisplayedValue(
            String output,
            String itemName,
            double expectedValue,
            String... labelKeywords
    ) {
        String line = findLine(output, labelKeywords);

        assertTrue(
                line != null,
                "Missing " + itemName + " line. Display its label and calculated value."
        );

        double actualValue = getDisplayedNumber(line);

        assertTrue(
                !Double.isNaN(actualValue),
                itemName + " line was found, but it has no readable numeric result: " + line
        );

        assertTrue(
                Math.abs(actualValue - expectedValue) < 0.01,
                itemName + " is incorrect. Expected " + expectedValue
                        + " but found " + actualValue + "."
        );
    }

    @Test
    @DisplayName("Activity prints output")
    void testOutputIsNotEmpty() {
        assertFalse(
                runActivity().trim().isEmpty(),
                "Activity output is empty. Print the expense calculation results."
        );
    }

    @Test
    @DisplayName("Displays the activity heading")
    void testActivityHeading() {
        String output = runActivity().toLowerCase(Locale.ROOT);

        assertTrue(
                output.contains("monthly expense breakdown")
                        || output.contains("expense percentage")
                        || output.contains("expense calculator"),
                "Activity heading is missing. Display a heading for the expense calculator."
        );
    }

    @Test
    @DisplayName("Displays the correct total income")
    void testIncome() {
        assertDisplayedValue(
                runActivity(),
                "Total income",
                50000.00,
                "total income",
                "income"
        );
    }

    @Test
    @DisplayName("Calculates the correct food allowance percentage")
    void testFoodAllowancePercentage() {
        assertPercentage(
                runActivity(),
                "Food Allowance",
                30.0,
                "food allowance",
                "food"
        );
    }

    @Test
    @DisplayName("Calculates the correct transportation percentage")
    void testTransportationPercentage() {
        assertPercentage(
                runActivity(),
                "Transportation",
                5.0,
                "transportation",
                "transport"
        );
    }

    @Test
    @DisplayName("Calculates the correct rent percentage")
    void testRentPercentage() {
        assertPercentage(
                runActivity(),
                "Rent",
                9.0,
                "rent"
        );
    }

    @Test
    @DisplayName("Calculates the correct utility bill percentage")
    void testUtilityBillPercentage() {
        assertPercentage(
                runActivity(),
                "Utility Bill",
                7.0,
                "utility bill",
                "utility"
        );
    }

    @Test
    @DisplayName("Calculates the correct remaining balance")
    void testRemainingBalance() {
        assertDisplayedValue(
                runActivity(),
                "Remaining balance",
                24500.00,
                "remaining balance",
                "balance"
        );
    }

    private void assertPercentage(
            String output,
            String itemName,
            double expectedPercentage,
            String... labelKeywords
    ) {
        String line = findLine(output, labelKeywords);

        assertTrue(
                line != null,
                "Missing " + itemName + " line. Display its label and calculated percentage."
        );

        Matcher percentageMatcher =
                Pattern.compile("(-?\\d[\\d,]*(?:\\.\\d+)?)\\s*%").matcher(line);

        assertTrue(
                percentageMatcher.find(),
                itemName + " line is missing a percentage value with a % symbol: " + line
        );

        double actualPercentage;
        try {
            actualPercentage = Double.parseDouble(
                    percentageMatcher.group(1).replace(",", "")
            );
        } catch (NumberFormatException exception) {
            throw new AssertionError(
                    "Could not read the " + itemName + " percentage from: " + line
            );
        }

        assertTrue(
                Math.abs(actualPercentage - expectedPercentage) < 0.01,
                itemName + " percentage is incorrect. Expected "
                        + expectedPercentage + "% but found " + actualPercentage + "%."
        );

    }
}