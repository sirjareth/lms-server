package com.joysistvi.s09.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S09 Grades Average Report Test Suite")
public class GradesAverageReport_ActivityTest {

    private String runActivity(String[] subjects, String[] studentNames, int[][] grades) {
        StringBuilder input = new StringBuilder()
                .append(studentNames.length).append('\n')
                .append(subjects.length).append('\n');

        for (String subject : subjects) {
            input.append(subject).append('\n');
        }

        for (int student = 0; student < studentNames.length; student++) {
            input.append(studentNames[student]).append('\n');
            for (int subject = 0; subject < subjects.length; subject++) {
                input.append(grades[student][subject]).append('\n');
            }
        }

        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream();

        try {
            System.setIn(new ByteArrayInputStream(input.toString().getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(capturedOutput, true, StandardCharsets.UTF_8));
            GradesAverageReport_Activity.main(new String[]{});
            return capturedOutput.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    private String getReportSection(String output) {
        int reportStart = output.toLowerCase(Locale.ROOT).indexOf("grades report");
        assertTrue(reportStart >= 0,
                "Grades Report is missing. Display a report containing student grades and averages.");
        return output.substring(reportStart);
    }

    private String[] getTableCells(String line) {
        String trimmedLine = line.trim();
        if (trimmedLine.contains("|")) {
            return Arrays.stream(trimmedLine.split("\\s*\\|\\s*"))
                    .map(String::trim)
                    .filter(cell -> !cell.isEmpty())
                    .toArray(String[]::new);
        }

        String[] alignedColumns = trimmedLine.split("\\s{2,}");
        if (alignedColumns.length > 1) {
            return Arrays.stream(alignedColumns).map(String::trim).toArray(String[]::new);
        }

        return trimmedLine.split("\\s+");
    }

    private void assertReportMatches(String output, String[] subjects, String[] studentNames, int[][] grades) {
        String report = getReportSection(output);
        String[] header = report.lines()
                .map(this::getTableCells)
                .filter(cells -> (containsCell(cells, "Student") || containsCell(cells, "Student Name"))
                        && containsCell(cells, "Average")
                        && Arrays.stream(subjects).allMatch(subject -> containsCell(cells, subject)))
                .findFirst()
                .orElse(null);

        assertTrue(header != null,
                "Grades Report needs a table header with Student, each entered subject, and Average columns.");

        int[] metricHeaderPositions = new int[subjects.length + 1];
        for (int subject = 0; subject < subjects.length; subject++) {
            metricHeaderPositions[subject] = findCellIndex(header, subjects[subject]);
        }
        metricHeaderPositions[subjects.length] = findCellIndex(header, "Average");

        for (int student = 0; student < studentNames.length; student++) {
            String name = studentNames[student];
            String[] row = report.lines()
                    .map(this::getTableCells)
                    .filter(cells -> cells.length > 0 && cells[0].equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(new String[0]);

            assertTrue(row.length > 0, "Grades Report is missing the row for student " + name + ".");

            int total = 0;
            for (int subject = 0; subject < subjects.length; subject++) {
                int grade = grades[student][subject];
                total += grade;

                int columnPosition = 1;
                for (int otherMetricPosition : metricHeaderPositions) {
                    if (otherMetricPosition < metricHeaderPositions[subject]) columnPosition++;
                }

                assertTrue(columnPosition < row.length && row[columnPosition].matches("\\d+(?:[.,]\\d+)?"),
                        "Grades Report row for " + name + " is missing a numeric value under "
                                + subjects[subject] + ".");
                double actualGrade = Double.parseDouble(row[columnPosition].replace(',', '.'));
                assertTrue(Math.abs(actualGrade - grade) < 0.005,
                        "Incorrect grade under " + subjects[subject] + " for " + name
                                + ": expected " + grade + ", found " + row[columnPosition] + ".");
            }

            String expectedAverage = String.format(Locale.US, "%.2f", (double) total / grades[student].length);
            int averageColumnPosition = 1;
            for (int metricPosition : metricHeaderPositions) {
                if (metricPosition < metricHeaderPositions[subjects.length]) averageColumnPosition++;
            }

            assertTrue(averageColumnPosition < row.length,
                    "Grades Report row for " + name + " is missing the Average value.");
            String actualAverage = row[averageColumnPosition].replace(',', '.');
            assertTrue(actualAverage.matches("\\d+\\.\\d{2}") && actualAverage.equals(expectedAverage),
                    "Grades Report row for " + name + " should show the correct two-decimal average "
                            + expectedAverage + "; found: " + row[averageColumnPosition] + ".");
        }
    }

    private boolean containsCell(String[] cells, String expected) {
        return findCellIndex(cells, expected) >= 0;
    }

    private int findCellIndex(String[] cells, String expected) {
        for (int index = 0; index < cells.length; index++) {
            if (cells[index].equalsIgnoreCase(expected)) return index;
        }
        return -1;
    }

    @Test
    @DisplayName("Works with four students and five subjects")
    void testFourStudentsAndFiveSubjects() {
        String[] subjects = {"Math", "English", "Science", "History", "Programming"};
        String[] students = {"Aira", "Ben", "Carla", "Diego"};
        int[][] grades = {
                {80, 85, 90, 95, 100},
                {70, 75, 80, 85, 90},
                {100, 90, 80, 70, 60},
                {65, 70, 75, 80, 85}
        };

        assertReportMatches(runActivity(subjects, students, grades), subjects, students, grades);
    }

    @Test
    @DisplayName("Adjusts to a different size with two students and three subjects")
    void testTwoStudentsAndThreeSubjects() {
        String[] subjects = {"Filipino", "English", "Java"};
        String[] students = {"Mika", "Noel"};
        int[][] grades = {
                {88, 92, 90},
                {70, 80, 90}
        };

        assertReportMatches(runActivity(subjects, students, grades), subjects, students, grades);
    }

    @Test
    @DisplayName("Handles a single student and a single subject")
    void testOneStudentAndOneSubject() {
        String[] subjects = {"Programming"};
        String[] students = {"Rico"};
        int[][] grades = {{87}};

        assertReportMatches(runActivity(subjects, students, grades), subjects, students, grades);
    }
}
