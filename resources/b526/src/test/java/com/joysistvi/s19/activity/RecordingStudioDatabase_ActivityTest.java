package com.joysistvi.s19.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S19 Recording Studio Database File Check")
public class RecordingStudioDatabase_ActivityTest {
    private static final Path DATABASE_FOLDER = Path.of(
            "src/main/java/com/joysistvi/s19/activity/database"
    );

    @Test
    @DisplayName("The studio_db.sql export exists")
    void testSqlExportExists() {
        Path sqlFile = DATABASE_FOLDER.resolve("studio_db.sql");
        assertTrue(
                Files.isRegularFile(sqlFile),
                "Required database export is missing. Add studio_db.sql inside " + DATABASE_FOLDER + "."
        );
    }

    @Test
    @DisplayName("The studio_db_design.pdf file exists")
    void testDatabaseDesignPdfExists() {
        Path designFile = DATABASE_FOLDER.resolve("studio_db_design.pdf");
        assertTrue(
                Files.isRegularFile(designFile),
                "Required database design file is missing. Add studio_db_design.pdf inside " + DATABASE_FOLDER + "."
        );
    }
}
