package com.joysistvi.s22.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static checks for Playlist structure and wiring. No app launch or live database connection is used. */
@DisplayName("CSP1 S22 Playlist Entity")
class Playlist_ActivityTest {
    private static final String ROOT = "src/main/java/com/joysistvi/recordingapp/";

    private String source(String relativePath, String fileName, String expectedPackage) throws Exception {
        Path path = Path.of(ROOT + relativePath);
        assertTrue(Files.isRegularFile(path),
                "Required file " + fileName + " was not found at " + path + ". Add it to the existing recordingapp project.");
        String text = Files.readString(path).replaceAll("(?s)/\\*.*?\\*/", " ");
        text = text.replaceAll("(?m)//.*$", " ");
        assertTrue(Pattern.compile("(?m)^\\s*package\\s+" + Pattern.quote(expectedPackage) + "\\s*;")
                        .matcher(text).find(),
                fileName + " should declare package " + expectedPackage + ".");
        return text;
    }

    private void declaresType(String text, String kind, String name, String file) {
        assertTrue(Pattern.compile("\\b" + kind + "\\s+" + Pattern.quote(name) + "\\b").matcher(text).find(),
                file + " should declare " + kind + " " + name + ".");
    }

    private String parameters(String... types) {
        if (types.length == 0) return "\\s*";
        StringBuilder regex = new StringBuilder("\\s*");
        for (int i = 0; i < types.length; i++) {
            if (i > 0) regex.append("\\s*,\\s*");
            regex.append("(?:final\\s+)?").append(Pattern.quote(types[i])).append("\\s+\\w+");
        }
        return regex.append("\\s*").toString();
    }

    private void declaresMethod(String text, String name, String file, String... parameterTypes) {
        String regex = "(?m)^\\s*(?:(?:public|protected|private|static|final|abstract|default|synchronized)\\s+)*"
                + "[\\w$<>?,.\\[\\] ]+\\s+" + Pattern.quote(name) + "\\s*\\("
                + parameters(parameterTypes) + "\\)\\s*(?:throws\\s+[\\w$.,\\s]+)?[;{]";
        assertTrue(Pattern.compile(regex).matcher(text).find(),
                file + " is missing " + name + "(" + String.join(", ", parameterTypes) + ").");
    }

    private void includes(String text, String label, String... required) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (String item : required) {
            assertTrue(lower.contains(item.toLowerCase(Locale.ROOT)),
                    label + " should include the required element " + item + ".");
        }
    }

    private boolean archiveConditionIs(String source, int value) {
        String literalCondition = "is_archived\\s*=\\s*" + value + "\\b";
        String parameterCondition = "is_archived\\s*=\\s*\\?";
        String boundValue = "(?s).*?\\.setInt\\s*\\(\\s*\\d+\\s*,\\s*" + value + "\\s*\\).*";
        String booleanValue = value == 1 ? "true" : "false";
        String booleanBinding = "(?s).*?\\.setBoolean\\s*\\(\\s*\\d+\\s*,\\s*archived\\s*\\).*";
        String booleanHelperCall = "(?s).*?findByArchivedStatus\\s*\\(\\s*" + booleanValue + "\\s*\\).*";
        return Pattern.compile(literalCondition).matcher(source).find()
                || (Pattern.compile(parameterCondition).matcher(source).find()
                && Pattern.compile(boundValue).matcher(source).matches())
                || (Pattern.compile(parameterCondition).matcher(source).find()
                && Pattern.compile(booleanBinding).matcher(source).matches()
                && Pattern.compile(booleanHelperCall).matcher(source).matches());
    }

    @Test
    @DisplayName("Defines the Playlist model and its core properties")
    void playlistModel() throws Exception {
        String model = source("model/Playlist.java", "Playlist.java", "com.joysistvi.recordingapp.model");
        declaresType(model, "class", "Playlist", "Playlist.java");
        assertTrue(Pattern.compile("\\bprivate\\s+int\\s+id\\s*;").matcher(model).find(),
                "Playlist should have a private int ID field.");
        assertTrue(Pattern.compile("\\bprivate\\s+String\\s+name\\s*;").matcher(model).find(),
                "Playlist should have a private String name field.");
        assertTrue(Pattern.compile("\\bprivate\\s+int\\s+userId\\s*;").matcher(model).find(),
                "Playlist should have a private int userId field for its owner.");
        for (String method : new String[]{"getId", "setId", "getName", "setName", "getUserId", "setUserId"}) {
            assertTrue(Pattern.compile("\\b" + method + "\\s*\\(").matcher(model).find(),
                    "Playlist.java should provide " + method + "().");
        }
        assertTrue(Pattern.compile("\\bPlaylist\\s*\\(").matcher(model).find(),
                "Playlist.java should provide a constructor.");
    }

    @Test
    @DisplayName("Declares the required Playlist repository operations")
    void repositoryContract() throws Exception {
        String contract = source("repository/PlaylistRepository.java", "PlaylistRepository.java",
                "com.joysistvi.recordingapp.repository");
        declaresType(contract, "interface", "PlaylistRepository", "PlaylistRepository.java");
        String[][] methods = {
                {"findAllActive"}, {"findAllArchived"}, {"save", "Playlist"}, {"update", "Playlist"},
                {"deleteById", "int"}, {"archiveById", "int"}, {"restoreById", "int"},
                {"searchByName", "String"}
        };
        for (String[] method : methods) {
            String[] params = new String[method.length - 1];
            System.arraycopy(method, 1, params, 0, params.length);
            declaresMethod(contract, method[0], "PlaylistRepository.java", params);
        }
    }

    @Test
    @DisplayName("Uses JDBC and playlist SQL in the repository implementation")
    void repositoryImplementation() throws Exception {
        String implementation = source("repository/PlaylistRepositoryImpl.java", "PlaylistRepositoryImpl.java",
                "com.joysistvi.recordingapp.repository");
        declaresType(implementation, "class", "PlaylistRepositoryImpl", "PlaylistRepositoryImpl.java");
        includes(implementation, "PlaylistRepositoryImpl", "PlaylistRepository", "DbConnection", "PreparedStatement",
                "executeQuery", "executeUpdate", "SQLException", "try (", "playlists", "user_id", "is_archived", "like");
        assertTrue(archiveConditionIs(implementation, 0),
                "Active playlist queries should filter for is_archived = 0.");
        assertTrue(archiveConditionIs(implementation, 1),
                "Archived playlist queries should filter for is_archived = 1.");
        assertTrue(Pattern.compile("(?i)update\\s+playlists\\s+set\\s+is_archived\\s*=\\s*1").matcher(implementation).find()
                        || (Pattern.compile("(?i)update\\s+playlists\\s+set\\s+is_archived\\s*=\\s*\\?").matcher(implementation).find()
                        && Pattern.compile("(?s).*?\\.setInt\\s*\\(\\s*\\d+\\s*,\\s*1\\s*\\).*", Pattern.CASE_INSENSITIVE).matcher(implementation).matches()),
                "Archiving should update playlists.is_archived to 1.");
        assertTrue(Pattern.compile("(?i)update\\s+playlists\\s+set\\s+is_archived\\s*=\\s*0").matcher(implementation).find()
                        || (Pattern.compile("(?i)update\\s+playlists\\s+set\\s+is_archived\\s*=\\s*\\?").matcher(implementation).find()
                        && Pattern.compile("(?s).*?\\.setInt\\s*\\(\\s*\\d+\\s*,\\s*0\\s*\\).*", Pattern.CASE_INSENSITIVE).matcher(implementation).matches()),
                "Restoring should update playlists.is_archived to 0.");
    }

    @Test
    @DisplayName("Provides the required Playlist service methods and validates inputs")
    void serviceLayer() throws Exception {
        String contract = source("service/PlaylistService.java", "PlaylistService.java",
                "com.joysistvi.recordingapp.service");
        declaresType(contract, "interface", "PlaylistService", "PlaylistService.java");
        String implementation = source("service/PlaylistServiceImpl.java", "PlaylistServiceImpl.java",
                "com.joysistvi.recordingapp.service");
        declaresType(implementation, "class", "PlaylistServiceImpl", "PlaylistServiceImpl.java");

        String[][] methods = {
                {"getAllActivePlaylists"}, {"getAllArchivedPlaylists"},
                {"createPlaylist", "String", "int"}, {"updatePlaylist", "int", "String", "int"},
                {"deletePlaylist", "int"}, {"archivePlaylist", "int"}, {"restorePlaylist", "int"},
                {"searchPlaylists", "String"}
        };
        for (String[] method : methods) {
            String[] params = new String[method.length - 1];
            System.arraycopy(method, 1, params, 0, params.length);
            declaresMethod(contract, method[0], "PlaylistService.java", params);
            declaresMethod(implementation, method[0], "PlaylistServiceImpl.java", params);
        }
        includes(implementation, "PlaylistServiceImpl", "PlaylistRepository");
        assertTrue(Pattern.compile("\\b(?:trim\\s*\\(\\s*\\)\\.isEmpty\\s*\\(\\s*\\)|isBlank\\s*\\(\\s*\\))")
                        .matcher(implementation).find(),
                "Reject blank playlist names and search terms in the service layer.");
        assertTrue(Pattern.compile("\\b(?:id|userId)\\s*(?:<=\\s*0|<\\s*1|==\\s*0)").matcher(implementation).find(),
                "Reject non-positive playlist or user IDs in the service layer.");
    }

    @Test
    @DisplayName("Provides the Playlist menu and wires dashboard option 4")
    void viewAndDashboard() throws Exception {
        String view = source("cliview/PlaylistView.java", "PlaylistView.java",
                "com.joysistvi.recordingapp.cliview");
        declaresType(view, "class", "PlaylistView", "PlaylistView.java");
        declaresMethod(view, "handleMenu", "PlaylistView.java");
        includes(view, "PlaylistView", "PlaylistService", "Scanner", "getAllActivePlaylists",
                "getAllArchivedPlaylists", "createPlaylist", "updatePlaylist", "deletePlaylist",
                "archivePlaylist", "restorePlaylist", "searchPlaylists");

        String app = source("App.java", "App.java", "com.joysistvi.recordingapp");
        declaresType(app, "class", "App", "App.java");
        includes(app, "App", "PlaylistRepositoryImpl", "PlaylistServiceImpl", "PlaylistView",
                "Playlist Management", "playlistView.handleMenu");
        assertTrue(Pattern.compile("case\\s+4\\s*(?:->|:)[\\s\\S]{0,120}playlistView\\.handleMenu\\s*\\(")
                        .matcher(app).find(),
                "Connect dashboard option 4 (Playlist Management) to playlistView.handleMenu().");
    }
}

