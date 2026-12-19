package com.joysistvi.s20.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static source checks only. This suite never connects to MySQL or executes database operations. */
@DisplayName("S20 Recording Studio Albums and Songs")
class RecordingStudioCrud_ActivityTest {
    private static final Path SOURCE_FILE = Path.of(
            "src/main/java/com/joysistvi/s20/activity/Main.java"
    );

    private String source() throws Exception {
        assertTrue(Files.isRegularFile(SOURCE_FILE),
                "Main.java was not found at " + SOURCE_FILE
                        + ". Check the package com.joysistvi.s20.activity and filename Main.java.");
        String text = Files.readString(SOURCE_FILE).replaceAll("(?s)/\\*.*?\\*/", " ");
        return text.replaceAll("(?m)//.*$", " ");
    }

    private String body(String source, String methodName, String parameters) {
        Pattern declaration = Pattern.compile("(?s)\\b(?:public|protected|private)?\\s*static\\s+void\\s+"
                + Pattern.quote(methodName) + "\\s*\\(" + parameters + "\\)\\s*\\{");
        Matcher matcher = declaration.matcher(source);
        assertTrue(matcher.find(), "Missing Main." + methodName + "(" + parameters
                + "). Add the required static void method in Main.java.");

        int open = source.indexOf('{', matcher.start());
        int depth = 0;
        boolean string = false, character = false, escaped = false;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (escaped) { escaped = false; continue; }
            if ((string || character) && c == '\\') { escaped = true; continue; }
            if (!character && c == '"') string = !string;
            else if (!string && c == '\'') character = !character;
            else if (!string && !character && c == '{') depth++;
            else if (!string && !character && c == '}' && --depth == 0) {
                return source.substring(open + 1, i).toLowerCase(Locale.ROOT);
            }
        }
        throw new AssertionError("Could not read Main." + methodName + "() body.");
    }

    private void contains(String text, String method, String... terms) {
        for (String term : terms) {
            assertTrue(text.contains(term.toLowerCase(Locale.ROOT)),
                    "Review Main." + method + "(): its SQL/JDBC code should include " + term + ".");
        }
    }

    private String params(String types) {
        // `types` is a comma-separated sequence of Java parameter types.
        if (types.isEmpty()) return "\\s*";
        String[] parts = types.split(",");
        StringBuilder regex = new StringBuilder("\\s*");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) regex.append("\\s*,\\s*");
            regex.append(Pattern.quote(parts[i])).append("\\s+\\w+");
        }
        return regex.append("\\s*").toString();
    }

    private void requireMethod(String source, String name, String types) {
        body(source, name, params(types));
    }

    private String existingMethodName(String source, String singular, String plural, String types) {
        String parameterPattern = params(types);
        for (String name : new String[]{plural, singular}) {
            Pattern declaration = Pattern.compile("(?s)\\b(?:public|protected|private)?\\s*static\\s+void\\s+"
                    + Pattern.quote(name) + "\\s*\\(" + parameterPattern + "\\)\\s*\\{");
            if (declaration.matcher(source).find()) return name;
        }
        assertTrue(false, "Add either Main." + singular + "(" + types + ") or Main." + plural
                + "(" + types + "); both singular and plural method names are accepted.");
        return singular;
    }

    @Test
    @DisplayName("Uses the specified package, Main class, and required methods")
    void requiredPackageClassAndMethods() throws Exception {
        String text = source();
        assertTrue(Pattern.compile("(?m)^\\s*package\\s+com\\.joysistvi\\.s20\\.activity\\s*;")
                        .matcher(text).find(),
                "Use package com.joysistvi.s20.activity in Main.java.");
        assertTrue(Pattern.compile("\\bclass\\s+Main\\b").matcher(text).find(),
                "The activity requires a class named Main.");

        String[][] required = {
                {"viewAllAlbums", ""}, {"viewArchivedAlbums", ""},
                {"createAlbum", "String,int,int"}, {"updateAlbum", "int,String,int,int"},
                {"deleteAlbum", "int"}, {"archiveAlbum", "int"}, {"restoreAlbum", "int"},
                {"viewAllSongs", ""}, {"viewArchivedSongs", ""},
                {"createSong", "String,String,String,int"},
                {"updateSong", "int,String,String,String,int"}, {"deleteSong", "int"},
                {"archiveSong", "int"}, {"restoreSong", "int"}
        };
        for (String[] item : required) requireMethod(text, item[0], item[1]);
        existingMethodName(text, "searchAlbum", "searchAlbums", "String");
        existingMethodName(text, "searchSong", "searchSongs", "String");
    }

    @Test
    @DisplayName("Implements album CRUD, search, archive, and restore queries")
    void albumMethods() throws Exception {
        String text = source();
        String read = body(text, "viewAllAlbums", params(""));
        contains(read, "viewAllAlbums", "select", "albums", "artists", "join", "artist_id", "executequery");

        String archived = body(text, "viewArchivedAlbums", params(""));
        contains(archived, "viewArchivedAlbums", "select", "albums", "is_archived", "executequery");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*1").matcher(archived).find(),
                "Archived album listing should filter for is_archived = 1.");

        String searchName = existingMethodName(text, "searchAlbum", "searchAlbums", "String");
        String search = body(text, searchName, params("String"));
        contains(search, searchName, "albums", "like", "preparestatement", "executequery");

        checkMutation(text, "createAlbum", params("String,int,int"), "insert", "albums", "name", "year", "artist_id");
        checkMutation(text, "updateAlbum", params("int,String,int,int"), "update", "albums", "name", "year", "artist_id", "where", "id");
        checkMutation(text, "deleteAlbum", params("int"), "delete", "albums", "where", "id");
        checkArchiveMutation(text, "archiveAlbum", "albums", "1");
        checkArchiveMutation(text, "restoreAlbum", "albums", "0");
    }

    @Test
    @DisplayName("Implements song CRUD, search, archive, and restore queries")
    void songMethods() throws Exception {
        String text = source();
        String read = body(text, "viewAllSongs", params(""));
        contains(read, "viewAllSongs", "select", "songs", "albums", "join", "album_id", "executequery");

        String archived = body(text, "viewArchivedSongs", params(""));
        contains(archived, "viewArchivedSongs", "select", "songs", "is_archived", "executequery");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*1").matcher(archived).find(),
                "Archived song listing should filter for is_archived = 1.");

        String searchName = existingMethodName(text, "searchSong", "searchSongs", "String");
        String search = body(text, searchName, params("String"));
        contains(search, searchName, "songs", "like", "preparestatement", "executequery");

        checkMutation(text, "createSong", params("String,String,String,int"), "insert", "songs", "title", "genre", "length", "album_id");
        checkMutation(text, "updateSong", params("int,String,String,String,int"), "update", "songs", "title", "genre", "length", "album_id", "where", "id");
        checkMutation(text, "deleteSong", params("int"), "delete", "songs", "where", "id");
        checkArchiveMutation(text, "archiveSong", "songs", "1");
        checkArchiveMutation(text, "restoreSong", "songs", "0");
    }

    @Test
    @DisplayName("Uses the JDBC resource and error-handling pattern")
    void jdbcResourceHandling() throws Exception {
        String text = source().toLowerCase(Locale.ROOT);
        assertTrue(Pattern.compile("try\\s*\\(").matcher(text).find(),
                "Use try-with-resources to close JDBC connections, statements, and result sets.");
        assertTrue(text.contains("sqlexception"),
                "Handle SQLException so database errors are reported instead of silently ignored.");
    }

    private void checkMutation(String source, String name, String parameters, String... sqlTerms) {
        String method = body(source, name, parameters);
        String[] required = new String[sqlTerms.length + 2];
        required[0] = "preparestatement";
        required[1] = "executeupdate";
        System.arraycopy(sqlTerms, 0, required, 2, sqlTerms.length);
        contains(method, name, required);
        assertTrue(method.contains("?") && Pattern.compile("\\.set\\w+\\s*\\(").matcher(method).find(),
                "Use ? placeholders and bind the supplied values in Main." + name + "().");
    }

    private void checkArchiveMutation(String source, String name, String table, String value) {
        String method = body(source, name, params("int"));
        contains(method, name, "update", table, "is_archived", "preparestatement", "executeupdate");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*" + value).matcher(method).find(),
                "Main." + name + "() should set is_archived to " + value + ".");
        assertTrue(method.contains("?") && Pattern.compile("\\.set\\w+\\s*\\(").matcher(method).find(),
                "Use a ? placeholder and bind the record ID in Main." + name + "().");
    }
}



