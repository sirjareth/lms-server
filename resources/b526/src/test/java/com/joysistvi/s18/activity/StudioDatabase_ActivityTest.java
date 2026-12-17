package com.joysistvi.s18.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S18 Studio Database File Check")
public class StudioDatabase_ActivityTest {
    private static final Path SQL_FILE = Path.of(
            "src/main/java/com/joysistvi/s18/activity/database/studio_db.sql"
    );

    @Test
    @DisplayName("Required studio_db.sql file exists")
    void testStudioDatabaseFileExists() {
        assertTrue(
                Files.isRegularFile(SQL_FILE),
                "Required SQL file was not found. Add studio_db.sql at " + SQL_FILE + "."
        );
    }
}
