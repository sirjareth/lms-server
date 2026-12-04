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

    private void assertTypeMentioned(String output, String type, String message) {
        String regex = "(?i)\\b" + Pattern.quote(type) + "\\b";

        assertTrue(
                Pattern.compile(regex).matcher(output).find(),
                message
        );
    }

    @Test
    @DisplayName("Activity prints output")
    void testOutputIsNotEmpty() {
        assertFalse(
                runActivity().trim().isEmpty(),
                "Console output should not be empty."
        );
    }

    @Test
    @DisplayName("Displays String data type")
    void testStringOutput() {
        assertTypeMentioned(runActivity(), "String",
                "Output should mention the String data type.");
    }

    @Test
    @DisplayName("Displays char data type")
    void testCharOutput() {
        assertTypeMentioned(runActivity(), "char",
                "Output should mention the char data type.");
    }

    @Test
    @DisplayName("Displays byte data type")
    void testByteOutput() {
        assertTypeMentioned(runActivity(), "byte",
                "Output should mention the byte data type.");
    }

    @Test
    @DisplayName("Displays short data type")
    void testShortOutput() {
        assertTypeMentioned(runActivity(), "short",
                "Output should mention the short data type.");
    }

    @Test
    @DisplayName("Displays int data type")
    void testIntOutput() {
        assertTypeMentioned(runActivity(), "int",
                "Output should mention the int data type.");
    }

    @Test
    @DisplayName("Displays long data type")
    void testLongOutput() {
        assertTypeMentioned(runActivity(), "long",
                "Output should mention the long data type.");
    }

    @Test
    @DisplayName("Displays float data type")
    void testFloatOutput() {
        assertTypeMentioned(runActivity(), "float",
                "Output should mention the float data type.");
    }

    @Test
    @DisplayName("Displays double data type")
    void testDoubleOutput() {
        assertTypeMentioned(runActivity(), "double",
                "Output should mention the double data type.");
    }

    @Test
    @DisplayName("Displays boolean data type")
    void testBooleanOutput() {
        assertTypeMentioned(runActivity(), "boolean",
                "Output should mention the boolean data type.");
    }
}