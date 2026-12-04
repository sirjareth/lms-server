package com.joysistvi.s02.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DataType_Activity Test Suite")
public class DataType_ActivityTest extends ConsoleTestBase {

    private String runActivity() {
        DataType_Activity.main(new String[]{});
        return getOutput();
    }

    private void assertTypeAndValueDisplayed(String output, String type, String message) {
        String regex = "(?im)^.*\\b" + Pattern.quote(type)
                + "\\b.*[:=]\\s*\\S.*$";

        assertTrue(
                Pattern.compile(regex).matcher(output).find(),
                message
        );
    }

    @Test
    @DisplayName("Activity prints output")
    void testOutputIsNotEmpty() {
        assertFalse(runActivity().trim().isEmpty(), "Console output should not be empty.");
    }

    @Test
    @DisplayName("Displays a labeled String value")
    void testStringOutput() {
        assertTypeAndValueDisplayed(runActivity(), "String",
                "Display a String label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled char value")
    void testCharOutput() {
        assertTypeAndValueDisplayed(runActivity(), "char",
                "Display a char label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled byte value")
    void testByteOutput() {
        assertTypeAndValueDisplayed(runActivity(), "byte",
                "Display a byte label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled short value")
    void testShortOutput() {
        assertTypeAndValueDisplayed(runActivity(), "short",
                "Display a short label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled int value")
    void testIntOutput() {
        assertTypeAndValueDisplayed(runActivity(), "int",
                "Display an int label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled long value")
    void testLongOutput() {
        assertTypeAndValueDisplayed(runActivity(), "long",
                "Display a long label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled float value")
    void testFloatOutput() {
        assertTypeAndValueDisplayed(runActivity(), "float",
                "Display a float label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled double value")
    void testDoubleOutput() {
        assertTypeAndValueDisplayed(runActivity(), "double",
                "Display a double label and its value.");
    }

    @Test
    @DisplayName("Displays a labeled boolean value")
    void testBooleanOutput() {
        assertTypeAndValueDisplayed(runActivity(), "boolean",
                "Display a boolean label and its value.");
    }
}