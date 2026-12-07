package com.joysistvi.s10.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S10 String Class Test Suite")
public class StringMethods_ActivityTest {

    private static final Path SOURCE_FILE = Path.of(
            "src/main/java/com/joysistvi/s10/activity/StringMethods_Activity.java"
    );

    private String readStudentSource() throws Exception {
        assertTrue(
                Files.isRegularFile(SOURCE_FILE),
                "Required source file is missing: " + SOURCE_FILE
        );

        String source = Files.readString(SOURCE_FILE, StandardCharsets.UTF_8);
        // Ignore comments so a method name written only in a comment does not count as implementation.
        source = source.replaceAll("(?s)/\\*.*?\\*/", " ");
        return source.replaceAll("(?m)//.*$", " ");
    }

    private String runActivity() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream();

        try {
            System.setOut(new PrintStream(capturedOutput, true, StandardCharsets.UTF_8));
            StringMethods_Activity.main(new String[]{});
            return capturedOutput.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(originalOut);
        }
    }

    private void assertSourceUses(String sourcePattern, String method) throws Exception {
        assertTrue(
                Pattern.compile(sourcePattern).matcher(readStudentSource()).find(),
                "Include an actual call to the String method " + method + "() in the activity code."
        );
    }

    private String getPrintedResult(String output, String method) {
        Pattern resultLine = Pattern.compile(
                "(?im)^\\s*" + Pattern.quote(method)
                        + "\\s*(?:\\(\\s*\\))?\\s*[:=]\\s*(.*?)\\s*$"
        );
        Matcher matcher = resultLine.matcher(output);

        assertTrue(
                matcher.find(),
                "Print this method's result using the label " + method + "():"
        );
        return matcher.group(1).trim();
    }

    private void assertPrintedValue(String method, String expected, boolean ignoreCase) {
        String actual = getPrintedResult(runActivity(), method).replaceAll("\\s+", " ").trim();
        boolean matches = ignoreCase
                ? actual.equalsIgnoreCase(expected)
                : actual.equals(expected);

        assertTrue(
                matches,
                method + "() should display '" + expected + "' for the required example, but displayed '"
                        + actual + "'."
        );
    }

    @Test
    @DisplayName("Uses contains() and displays its result")
    void testContains() throws Exception {
        assertSourceUses("\\.\\s*contains\\s*\\(", "contains");
        assertPrintedValue("contains", "true", true);
    }

    @Test
    @DisplayName("Uses endsWith() and displays its result")
    void testEndsWith() throws Exception {
        assertSourceUses("\\.\\s*endsWith\\s*\\(", "endsWith");
        assertPrintedValue("endsWith", "true", true);
    }

    @Test
    @DisplayName("Uses startsWith() and displays its result")
    void testStartsWith() throws Exception {
        assertSourceUses("\\.\\s*startsWith\\s*\\(", "startsWith");
        assertPrintedValue("startsWith", "true", true);
    }

    @Test
    @DisplayName("Uses indexOf() and displays the correct index")
    void testIndexOf() throws Exception {
        assertSourceUses("\\.\\s*indexOf\\s*\\(", "indexOf");
        assertPrintedValue("indexOf", "7", false);
    }

    @Test
    @DisplayName("Uses trim() and displays the trimmed text")
    void testTrim() throws Exception {
        assertSourceUses("\\.\\s*trim\\s*\\(", "trim");
        assertPrintedValue("trim", "CodeGo Java Programming", false);
    }

    @Test
    @DisplayName("Uses replace() and displays the replaced text")
    void testReplace() throws Exception {
        assertSourceUses("\\.\\s*replace\\s*\\(", "replace");
        assertPrintedValue("replace", "CodeGo C++ Programming", false);
    }

    @Test
    @DisplayName("Uses toCharArray() and displays the characters in order")
    void testToCharArray() throws Exception {
        assertSourceUses("\\.\\s*toCharArray\\s*\\(", "toCharArray");

        String actual = getPrintedResult(runActivity(), "toCharArray");
        String charactersOnly = actual.replaceAll("[^A-Za-z]", "");
        assertTrue(
                charactersOnly.equals("CodeGo"),
                "toCharArray() should display the characters C, o, d, e, G, o in that order; displayed '"
                        + actual + "'."
        );
    }

    @Test
    @DisplayName("Uses String.valueOf() and displays the converted value")
    void testValueOf() throws Exception {
        assertSourceUses("\\bString\\s*\\.\\s*valueOf\\s*\\(", "valueOf");
        assertPrintedValue("valueOf", "42", false);
    }
}
