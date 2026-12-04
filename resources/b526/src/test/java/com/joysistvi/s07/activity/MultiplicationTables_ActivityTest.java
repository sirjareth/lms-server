package com.joysistvi.s07.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Multiplication Tables Activity Test Suite")
public class MultiplicationTables_ActivityTest extends ConsoleTestBase {
    private static final Pattern ROW_PATTERN = Pattern.compile(
            "(?m)^\\s*(\\d+)\\s*[xX]\\s*(\\d+)\\s*=\\s*(-?\\d+)\\s*$"
    );
    private static final Pattern TABLE_HEADING_PATTERN = Pattern.compile(
            "(?im)^\\s*(?:multiplication\\s+table\\s+(?:of\\s+)?|table\\s+(?:of\\s+)?)(\\d+)\\s*:?\\s*$"
    );

    private String runScannerActivity() {
        provideInput("5\n");
        MultiplicationTableScanner_Activity.main(new String[]{});
        return getOutput();
    }

    private String runNestedLoopsActivity() {
        MultiplicationTablesNested_Activity.main(new String[]{});
        return getOutput();
    }

    private List<MultiplicationRow> parseRows(String output) {
        Matcher matcher = ROW_PATTERN.matcher(output);
        List<MultiplicationRow> rows = new java.util.ArrayList<>();
        while (matcher.find()) {
            rows.add(new MultiplicationRow(
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3))
            ));
        }
        return rows;
    }

    private boolean hasTableHeading(String output, int tableNumber) {
        Matcher matcher = TABLE_HEADING_PATTERN.matcher(output);
        while (matcher.find()) {
            if (Integer.parseInt(matcher.group(1)) == tableNumber) return true;
        }
        return false;
    }

    @Test
    @DisplayName("Part 1 asks which multiplication table to display")
    void testScannerPromptsForTable() {
        String output = runScannerActivity();
        boolean hasPrompt = Pattern.compile(
                "(?i)(enter|input|choose|select).{0,80}(multiplication\\s+)?table"
        ).matcher(output).find();

        assertTrue(
                hasPrompt,
                "Part 1: Ask the user to enter or choose a multiplication table."
        );
    }

    @Test
    @DisplayName("Part 1 labels the selected table")
    void testScannerLabelsSelectedTable() {
        assertTrue(
                hasTableHeading(runScannerActivity(), 5),
                "Part 1: Display a heading identifying the selected table, 5."
        );
    }

    @Test
    @DisplayName("Part 1 displays only the selected table from 1 through 10")
    void testScannerDisplaysOnlySelectedTable() {
        String output = runScannerActivity();
        List<MultiplicationRow> rows = parseRows(output);
        assertEquals(10, rows.size(),
                "Part 1: The selected table must contain exactly 10 multiplication rows.");

        for (int otherTable = 1; otherTable <= 10; otherTable++) {
            if (otherTable != 5) {
                assertTrue(!hasTableHeading(output, otherTable),
                        "Part 1: Only the selected table should be shown; found an extra heading for table " + otherTable + ".");
            }
        }

        Set<Integer> multipliers = new HashSet<>();
        for (MultiplicationRow row : rows) {
            assertEquals(5, row.table,
                    "Part 1: Only the table selected by the checker (5) should be displayed.");
            multipliers.add(row.multiplier);
        }

        assertEquals(IntStream.rangeClosed(1, 10).boxed().collect(Collectors.toSet()), multipliers,
                "Part 1: Display every multiplier from 1 through 10 exactly once.");
    }

    @Test
    @DisplayName("Part 1 calculates each product correctly")
    void testScannerProducts() {
        for (MultiplicationRow row : parseRows(runScannerActivity())) {
            assertEquals(row.table * row.multiplier, row.product,
                    "Part 1: Incorrect product for " + row.table + " x " + row.multiplier + ".");
        }
    }

    @Test
    @DisplayName("Part 2 labels every table from 1 through 10")
    void testNestedLoopTableHeadings() {
        String output = runNestedLoopsActivity();
        for (int table = 1; table <= 10; table++) {
            assertTrue(hasTableHeading(output, table),
                    "Part 2: Missing a heading for multiplication table " + table + ".");
        }
    }

    @Test
    @DisplayName("Part 2 displays every table and multiplier exactly once")
    void testNestedLoopRowsCoverAllTables() {
        List<MultiplicationRow> rows = parseRows(runNestedLoopsActivity());
        assertEquals(100, rows.size(),
                "Part 2: Expected 100 rows: 10 tables with 10 multipliers each.");

        Set<String> pairs = new HashSet<>();
        for (MultiplicationRow row : rows) {
            assertTrue(row.table >= 1 && row.table <= 10,
                    "Part 2: Table number must be from 1 through 10; found " + row.table + ".");
            assertTrue(row.multiplier >= 1 && row.multiplier <= 10,
                    "Part 2: Multiplier must be from 1 through 10; found " + row.multiplier + ".");
            pairs.add(row.table + "x" + row.multiplier);
        }

        assertEquals(100, pairs.size(),
                "Part 2: Each table/multiplier pair from 1x1 through 10x10 must appear once.");
    }

    @Test
    @DisplayName("Part 2 calculates every product correctly")
    void testNestedLoopProducts() {
        List<MultiplicationRow> rows = parseRows(runNestedLoopsActivity());
        assertEquals(100, rows.size(),
                "Part 2: Cannot validate products because the complete set of 100 rows is missing.");

        for (MultiplicationRow row : rows) {
            assertEquals(row.table * row.multiplier, row.product,
                    "Part 2: Incorrect product for " + row.table + " x " + row.multiplier + ".");
        }
    }

    private static class MultiplicationRow {
        private final int table;
        private final int multiplier;
        private final int product;

        private MultiplicationRow(int table, int multiplier, int product) {
            this.table = table;
            this.multiplier = multiplier;
            this.product = product;
        }
    }
}
