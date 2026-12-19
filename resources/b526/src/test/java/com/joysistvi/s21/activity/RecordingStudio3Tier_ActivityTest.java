package com.joysistvi.s21.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static source checks only. The app is not launched and no database connection is made. */
@DisplayName("S21 Album and Song 3-Tier Architecture")
class RecordingStudio3Tier_ActivityTest {
    private static final String ROOT = "src/main/java/com/joysistvi/recordingapp/";

    private String source(String relativePath) throws IOException {
        Path path = Path.of(ROOT + relativePath);
        assertTrue(Files.isRegularFile(path),
                "Required source file is missing: " + path + ". Add it in the existing recordingapp package structure.");
        String text = Files.readString(path).replaceAll("(?s)/\\*.*?\\*/", " ");
        return text.replaceAll("(?m)//.*$", " ");
    }

    private void packageIs(String text, String packageName, String file) {
        assertTrue(Pattern.compile("(?m)^\\s*package\\s+" + Pattern.quote(packageName) + "\\s*;")
                        .matcher(text).find(),
                file + " should declare package " + packageName + ".");
    }

    private void typeExists(String text, String kind, String name, String file) {
        assertTrue(Pattern.compile("\\b" + kind + "\\s+" + Pattern.quote(name) + "\\b").matcher(text).find(),
                file + " should declare " + kind + " " + name + ".");
    }

    private String parameterPattern(String... types) {
        if (types.length == 0) return "\\s*";
        StringBuilder pattern = new StringBuilder("\\s*");
        for (int i = 0; i < types.length; i++) {
            if (i > 0) pattern.append("\\s*,\\s*");
            pattern.append("(?:final\\s+)?").append(Pattern.quote(types[i])).append("\\s+\\w+");
        }
        return pattern.append("\\s*").toString();
    }

    private void methodExists(String text, String name, String file, String... parameterTypes) {
        String regex = "(?m)^\\s*(?:(?:public|protected|private|static|final|abstract|default|synchronized)\\s+)*"
                + "(?:[A-Za-z_$][\\w$]*(?:<[^;{}]+>)?(?:\\[\\])?\\s+)+"
                + Pattern.quote(name) + "\\s*\\(" + parameterPattern(parameterTypes)
                + "\\)\\s*(?:throws\\s+[\\w$.,\\s]+)?[;{]";
        assertTrue(Pattern.compile(regex).matcher(text).find(),
                file + " is missing the declaration for " + name + "(" + String.join(", ", parameterTypes)
                        + "). Check the method name and parameter types.");
    }

    private void requireMethods(String text, String file, String[][] signatures) {
        for (String[] signature : signatures) {
            String[] types = new String[signature.length - 1];
            System.arraycopy(signature, 1, types, 0, types.length);
            methodExists(text, signature[0], file, types);
        }
    }

    private void hasTokens(String text, String label, String... tokens) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            assertTrue(lower.contains(token.toLowerCase(Locale.ROOT)),
                    label + " should include the required element: " + token + ".");
        }
    }

    private void field(String text, String type, String name, String file) {
        assertTrue(Pattern.compile("\\bprivate\\s+" + Pattern.quote(type) + "\\s+"
                        + Pattern.quote(name) + "\\s*;").matcher(text).find(),
                file + " should declare private " + type + " " + name + ";");
    }

    private void accessor(String text, String method, String file) {
        assertTrue(Pattern.compile("\\b" + Pattern.quote(method) + "\\s*\\(").matcher(text).find(),
                file + " should provide " + method + "().");
    }

    @Test
    @DisplayName("Declares Album and Song models with their required fields and accessors")
    void models() throws Exception {
        String album = source("model/Album.java");
        packageIs(album, "com.joysistvi.recordingapp.model", "Album.java");
        typeExists(album, "class", "Album", "Album.java");
        field(album, "int", "id", "Album.java");
        field(album, "String", "name", "Album.java");
        field(album, "int", "year", "Album.java");
        field(album, "int", "artistId", "Album.java");
        field(album, "String", "artistName", "Album.java");
        assertTrue(Pattern.compile("\\bprivate\\s+(?:boolean|Boolean)\\s+archived\\s*;").matcher(album).find(),
                "Album.java should declare a private boolean archived field for is_archived.");
        for (String name : new String[]{"getId", "setId", "getName", "setName", "getYear", "setYear",
                "getArtistId", "setArtistId", "getArtistName", "setArtistName", "getArchived", "isArchived", "setArchived"}) {
            accessor(album, name, "Album.java");
        }
        assertTrue(Pattern.compile("\\bAlbum\\s*\\(").matcher(album).find(),
                "Album.java should include a constructor for creating or loading Album objects.");

        String song = source("model/Song.java");
        packageIs(song, "com.joysistvi.recordingapp.model", "Song.java");
        typeExists(song, "class", "Song", "Song.java");
        field(song, "int", "id", "Song.java");
        field(song, "String", "title", "Song.java");
        field(song, "String", "genre", "Song.java");
        field(song, "String", "length", "Song.java");
        field(song, "int", "albumId", "Song.java");
        field(song, "String", "albumName", "Song.java");
        assertTrue(Pattern.compile("\\bprivate\\s+(?:boolean|Boolean)\\s+archived\\s*;").matcher(song).find(),
                "Song.java should declare a private boolean archived field for is_archived.");
        for (String name : new String[]{"getId", "setId", "getTitle", "setTitle", "getGenre", "setGenre",
                "getLength", "setLength", "getAlbumId", "setAlbumId", "getAlbumName", "setAlbumName",
                "getArchived", "isArchived", "setArchived"}) {
            accessor(song, name, "Song.java");
        }
        assertTrue(Pattern.compile("\\bSong\\s*\\(").matcher(song).find(),
                "Song.java should include a constructor for creating or loading Song objects.");
    }

    @Test
    @DisplayName("Implements Album repository operations and artist relationship queries")
    void albumRepository() throws Exception {
        String contract = source("repository/AlbumRepository.java");
        packageIs(contract, "com.joysistvi.recordingapp.repository", "AlbumRepository.java");
        typeExists(contract, "interface", "AlbumRepository", "AlbumRepository.java");
        String[][] methods = {
                {"findAllActive"}, {"findAllArchived"}, {"save", "Album"}, {"update", "Album"},
                {"deleteById", "int"}, {"archiveById", "int"}, {"restoreById", "int"},
                {"searchByName", "String"}, {"findById", "int"}
        };
        requireMethods(contract, "AlbumRepository.java", methods);

        String implementation = source("repository/AlbumRepositoryImpl.java");
        packageIs(implementation, "com.joysistvi.recordingapp.repository", "AlbumRepositoryImpl.java");
        typeExists(implementation, "class", "AlbumRepositoryImpl", "AlbumRepositoryImpl.java");
        requireMethods(implementation, "AlbumRepositoryImpl.java", methods);
        hasTokens(implementation, "AlbumRepositoryImpl", "DbConnection", "PreparedStatement", "executeQuery",
                "executeUpdate", "albums", "artists", "artist_id", "join", "is_archived", "like", "?");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*(?:0|\\?)").matcher(implementation).find(),
                "Album queries should distinguish active records using is_archived = 0 or a bound value.");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*(?:1|\\?)").matcher(implementation).find(),
                "Album queries should distinguish archived records using is_archived = 1 or a bound value.");
    }

    @Test
    @DisplayName("Implements Song repository operations and album relationship queries")
    void songRepository() throws Exception {
        String contract = source("repository/SongRepository.java");
        packageIs(contract, "com.joysistvi.recordingapp.repository", "SongRepository.java");
        typeExists(contract, "interface", "SongRepository", "SongRepository.java");
        String[][] methods = {
                {"findAllActive"}, {"findAllArchived"}, {"save", "Song"}, {"update", "Song"},
                {"deleteById", "int"}, {"archiveById", "int"}, {"restoreById", "int"},
                {"searchByTitle", "String"}, {"findById", "int"}
        };
        requireMethods(contract, "SongRepository.java", methods);

        String implementation = source("repository/SongRepositoryImpl.java");
        packageIs(implementation, "com.joysistvi.recordingapp.repository", "SongRepositoryImpl.java");
        typeExists(implementation, "class", "SongRepositoryImpl", "SongRepositoryImpl.java");
        requireMethods(implementation, "SongRepositoryImpl.java", methods);
        hasTokens(implementation, "SongRepositoryImpl", "DbConnection", "PreparedStatement", "executeQuery",
                "executeUpdate", "songs", "albums", "album_id", "join", "is_archived", "like", "?");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*(?:0|\\?)").matcher(implementation).find(),
                "Song queries should distinguish active records using is_archived = 0 or a bound value.");
        assertTrue(Pattern.compile("is_archived\\s*=\\s*(?:1|\\?)").matcher(implementation).find(),
                "Song queries should distinguish archived records using is_archived = 1 or a bound value.");
    }

    @Test
    @DisplayName("Declares Album and Song service methods and validates inputs")
    void services() throws Exception {
        String[][] albumMethods = {
                {"getAllActiveAlbums"}, {"getAllArchivedAlbums"}, {"getAlbumById", "int"},
                {"createAlbum", "String", "int", "int"}, {"updateAlbum", "int", "String", "int", "int"},
                {"deleteAlbum", "int"}, {"archiveAlbum", "int"}, {"restoreAlbum", "int"}, {"searchAlbums", "String"}
        };
        String albumContract = source("service/AlbumService.java");
        packageIs(albumContract, "com.joysistvi.recordingapp.service", "AlbumService.java");
        typeExists(albumContract, "interface", "AlbumService", "AlbumService.java");
        requireMethods(albumContract, "AlbumService.java", albumMethods);
        String albumService = source("service/AlbumServiceImpl.java");
        packageIs(albumService, "com.joysistvi.recordingapp.service", "AlbumServiceImpl.java");
        typeExists(albumService, "class", "AlbumServiceImpl", "AlbumServiceImpl.java");
        requireMethods(albumService, "AlbumServiceImpl.java", albumMethods);
        hasTokens(albumService, "AlbumServiceImpl", "AlbumRepository", "null", "trim", "isEmpty", "1900", "2100", "artistId");
        assertTrue(Pattern.compile("\\bid\\s*<=\\s*0").matcher(albumService).find(),
                "Album service should reject non-positive album IDs.");
        assertTrue(Pattern.compile("\\bartistId\\s*<=\\s*0").matcher(albumService).find(),
                "Album service should reject non-positive artist IDs.");

        String[][] songMethods = {
                {"getAllActiveSongs"}, {"getAllArchivedSongs"}, {"getSongById", "int"},
                {"createSong", "String", "String", "String", "int"},
                {"updateSong", "int", "String", "String", "String", "int"},
                {"deleteSong", "int"}, {"archiveSong", "int"}, {"restoreSong", "int"}, {"searchSongs", "String"}
        };
        String songContract = source("service/SongService.java");
        packageIs(songContract, "com.joysistvi.recordingapp.service", "SongService.java");
        typeExists(songContract, "interface", "SongService", "SongService.java");
        requireMethods(songContract, "SongService.java", songMethods);
        String songService = source("service/SongServiceImpl.java");
        packageIs(songService, "com.joysistvi.recordingapp.service", "SongServiceImpl.java");
        typeExists(songService, "class", "SongServiceImpl", "SongServiceImpl.java");
        requireMethods(songService, "SongServiceImpl.java", songMethods);
        hasTokens(songService, "SongServiceImpl", "SongRepository", "null", "trim", "isEmpty", "title", "genre", "length", "albumId");
        assertTrue(Pattern.compile("\\bid\\s*<=\\s*0").matcher(songService).find(),
                "Song service should reject non-positive song IDs.");
        assertTrue(Pattern.compile("\\balbumId\\s*<=\\s*0").matcher(songService).find(),
                "Song service should reject non-positive album IDs.");
    }

    @Test
    @DisplayName("Provides Album and Song CLI menus and wires them in App")
    void viewsAndAppWiring() throws Exception {
        String[][] albumViewMethods = {
                {"handleMenu"}, {"displayAllAlbums"}, {"displayArchivedAlbums"}, {"promptCreateAlbum"},
                {"promptUpdateAlbum"}, {"promptDeleteAlbum"}, {"promptArchiveAlbum"},
                {"promptRestoreAlbum"}, {"promptSearchAlbums"}
        };
        String albumView = source("cliview/AlbumView.java");
        packageIs(albumView, "com.joysistvi.recordingapp.cliview", "AlbumView.java");
        typeExists(albumView, "class", "AlbumView", "AlbumView.java");
        requireMethods(albumView, "AlbumView.java", albumViewMethods);
        hasTokens(albumView, "AlbumView", "AlbumService", "Scanner", "displayArchivedAlbums");

        String[][] songViewMethods = {
                {"handleMenu"}, {"displayAllSongs"}, {"displayArchivedSongs"}, {"promptCreateSong"},
                {"promptUpdateSong"}, {"promptDeleteSong"}, {"promptArchiveSong"},
                {"promptRestoreSong"}, {"promptSearchSongs"}
        };
        String songView = source("cliview/SongView.java");
        packageIs(songView, "com.joysistvi.recordingapp.cliview", "SongView.java");
        typeExists(songView, "class", "SongView", "SongView.java");
        requireMethods(songView, "SongView.java", songViewMethods);
        hasTokens(songView, "SongView", "SongService", "Scanner", "displayArchivedSongs");

        String app = source("App.java");
        packageIs(app, "com.joysistvi.recordingapp", "App.java");
        typeExists(app, "class", "App", "App.java");
        hasTokens(app, "App", "Scanner", "ArtistView", "AlbumRepositoryImpl", "AlbumServiceImpl", "AlbumView",
                "SongRepositoryImpl", "SongServiceImpl", "SongView", "handleMenu");
        methodExists(app, "main", "App.java", "String[]");
    }
}