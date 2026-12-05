package com.joysistvi.s08.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SingleDimensionalArray_Activity Test Suite")
public class SingleDimensionalArray_ActivityTest {

    private static final int[] INPUTS = {17, 26, 38, 49, 63};
    private static final int EXPECTED_SUM = 193;
    private static final double EXPECTED_AVERAGE = 38.6;

    private String runActivity() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream();

        String input = "17\n26\n38\n49\n63\n";

        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(capturedOutput, true, StandardCharsets.UTF_8));

            SingleDimensionalArray_Activity.main(new String[]{});

            return capturedOutput.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Program displays output")
    void testOutputIsNotEmpty() {
        assertFalse(
                runActivity().trim().isEmpty(),
                "Activity output is empty. Ask for and display the five numbers and their calculations."
        );
    }

    @Test
    @DisplayName("Program asks the user to enter numbers")
    void testPromptsForNumbers() {
        String output = runActivity();

        boolean hasNumberPrompt = Pattern.compile(
                "(?is)\\b(enter|input|provide|type)\\b.{0,100}\\b(five|5|numbers?|integers?|values?)\\b"
        ).matcher(output).find();

        assertTrue(
                hasNumberPrompt,
                "Prompt the user to enter five numbers."
        );
    }

    @Test
    @DisplayName("Program displays all five entered numbers in order")
    void testDisplaysEnteredNumbersInOrder() {
        String output = runActivity();
        int searchFrom = 0;

        for (int number : INPUTS) {
            Pattern numberPattern = Pattern.compile(
                    "(?<![\\d.])" + Pattern.quote(Integer.toString(number)) + "(?![\\d.])"
            );
            Matcher matcher = numberPattern.matcher(output);

            assertTrue(
                    matcher.find(searchFrom),
                    "Display all entered numbers in their original order. Missing or out of order: " + number
            );

            searchFrom = matcher.end();
        }
    }

    @Test
    @DisplayName("Program calculates and displays the correct sum")
    void testSumCalculation() {
        Double displayedSum = findLabeledValue(runActivity(), "sum", "total");

        assertNotNull(
                displayedSum,
                "Display the calculated sum with a clear label such as 'Sum' or 'Total'."
        );

        assertEquals(
                EXPECTED_SUM,
                displayedSum,
                0.0001,
                "The sum of the five entered numbers is incorrect."
        );
    }

    @Test
    @DisplayName("Program calculates and displays the correct average")
    void testAverageCalculation() {
        Double displayedAverage = findLabeledValue(runActivity(), "average", "mean");

        assertNotNull(
                displayedAverage,
                "Display the calculated average with a clear label such as 'Average' or 'Mean'."
        );

        assertEquals(
                EXPECTED_AVERAGE,
                displayedAverage,
                0.0001,
                "The average of the five entered numbers is incorrect."
        );
    }

    private Double findLabeledValue(String output, String... requestedLabels) {
        Pattern metricPattern = Pattern.compile(
                "(?i)\\b(sum|total|average|mean)\\b"
        );
        Pattern numberPattern = Pattern.compile("-?\\d[\\d,]*(?:\\.\\d+)?");

        for (String line : output.split("\\R")) {
            Matcher metricMatcher = metricPattern.matcher(line);

            while (metricMatcher.find()) {
                String foundLabel = metricMatcher.group(1).toLowerCase();
                boolean isRequestedLabel = false;

                for (String requestedLabel : requestedLabels) {
                    if (foundLabel.equals(requestedLabel.toLowerCase())) {
                        isRequestedLabel = true;
                        break;
                    }
                }

                if (!isRequestedLabel) continue;

                int valueStart = metricMatcher.end();
                int valueEnd = line.length();

                Matcher nextMetric = metricPattern.matcher(line);
                if (nextMetric.find(valueStart)) {
                    valueEnd = nextMetric.start();
                }

                Matcher numberMatcher = numberPattern.matcher(line.substring(valueStart, valueEnd));
                Double value = null;

                while (numberMatcher.find()) {
                    try {
                        value = Double.parseDouble(numberMatcher.group().replace(",", ""));
                    } catch (NumberFormatException ignored) {
                        // Continue and use the last readable number in this labeled section.
                    }
                }

                if (value != null) return value;
            }
        }

        return null;
    }
}