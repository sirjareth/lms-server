package com.joysistvi.s14.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S14 Inheritance with Pen Test Suite")
public class PenInheritance_ActivityTest {
    private static final String PACKAGE_NAME = "com.joysistvi.s14.activity.";
    private static final Path SOURCE_ROOT = Path.of("src/main/java/com/joysistvi/s14/activity");

    private Class<?> requireClass(String className) {
        try {
            return Class.forName(PACKAGE_NAME + className);
        } catch (ClassNotFoundException error) {
            throw new AssertionError(
                    "Required class not found: " + className + ". Check the package declaration and filename; expected package com.joysistvi.s14.activity.",
                    error
            );
        }
    }

    private void assertPublicClass(Class<?> type) {
        assertTrue(Modifier.isPublic(type.getModifiers()), "Declare " + type.getSimpleName() + " as a public class.");
    }

    private Method requirePublicMethod(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            return type.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException error) {
            throw new AssertionError("Missing required public method: " + type.getSimpleName() + "." + name + ".", error);
        }
    }

    private Method requireAnyPublicNoArgMethod(Class<?> type, String... names) {
        for (String name : names) {
            try {
                return type.getMethod(name);
            } catch (NoSuchMethodException ignored) {
                // Try the next accepted JavaBean getter name.
            }
        }
        throw new AssertionError("Missing public getter on " + type.getSimpleName() + ". Expected one of: " + String.join(", ", names) + ".");
    }

    private Constructor<?> requirePublicConstructor(Class<?> type, Class<?>... parameterTypes) {
        try {
            return type.getConstructor(parameterTypes);
        } catch (NoSuchMethodException error) {
            throw new AssertionError("Missing required public constructor for " + type.getSimpleName() + ".", error);
        }
    }

    private Field requirePrivateField(Class<?> type, String name, Class<?> expectedType) {
        Field field;
        try {
            field = type.getDeclaredField(name);
        } catch (NoSuchFieldException error) {
            throw new AssertionError("Add the required " + name + " field to " + type.getSimpleName() + ".", error);
        }
        assertTrue(Modifier.isPrivate(field.getModifiers()), type.getSimpleName() + "." + name + " must be private.");
        assertEquals(expectedType, field.getType(), type.getSimpleName() + "." + name + " has the wrong data type.");
        return field;
    }

    private Object construct(Class<?> type, Class<?>[] parameterTypes, Object... values) throws Exception {
        Constructor<?> constructor = requirePublicConstructor(type, parameterTypes);
        try {
            return constructor.newInstance(values);
        } catch (InvocationTargetException error) {
            throw new AssertionError(type.getSimpleName() + " constructor failed.", error.getCause());
        }
    }

    private String captureWrite(Object object) throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            requirePublicMethod(object.getClass(), "write").invoke(object);
            capture.flush();
            return captured.toString(StandardCharsets.UTF_8).trim();
        } catch (InvocationTargetException error) {
            throw new AssertionError(object.getClass().getSimpleName() + ".write() failed.", error.getCause());
        } finally {
            System.setOut(originalOut);
        }
    }

    private String runMain() throws Exception {
        Method main = requirePublicMethod(requireClass("Main"), "main", String[].class);
        assertTrue(Modifier.isStatic(main.getModifiers()), "Main.main(String[]) must be static.");
        PrintStream originalOut = System.out;

        ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "student-main-check");
            thread.setDaemon(true);
            return thread;
        });
        try {
            return executor.submit(() -> {
                ByteArrayOutputStream captured = new ByteArrayOutputStream();
                try (PrintStream capture = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    main.invoke(null, (Object) new String[]{});
                    capture.flush();
                    return captured.toString(StandardCharsets.UTF_8);
                } catch (InvocationTargetException error) {
                    throw new AssertionError("Main.main() failed.", error.getCause());
                } finally {
                    System.setOut(originalOut);
                }
            }).get(10, TimeUnit.SECONDS);
        } catch (TimeoutException error) {
            throw new AssertionError(
                    "Main.main() did not finish within 10 seconds. Do not wait for terminal input or leave an endless loop in Main.",
                    error
            );
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            if (cause instanceof Error reportedError) {
                throw reportedError;
            }
            throw new AssertionError("Main.main() failed.", cause);
        } finally {
            executor.shutdownNow();
            System.setOut(originalOut);
        }
    }

    private String readSource(String className) throws Exception {
        Path sourceFile = SOURCE_ROOT.resolve(className + ".java");
        assertTrue(Files.isRegularFile(sourceFile), "Required source file is missing: " + sourceFile + ".");
        return Files.readString(sourceFile, StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Pen has private shared fields, constructor, accessors, and base behavior")
    void testPenBaseClass() throws Exception {
        Class<?> pen = requireClass("Pen");
        assertPublicClass(pen);
        requirePrivateField(pen, "brand", String.class);
        requirePrivateField(pen, "color", String.class);
        requirePrivateField(pen, "weightInGrams", double.class);
        requirePublicConstructor(pen, String.class, String.class, double.class);
        requirePublicMethod(pen, "getBrand");
        requirePublicMethod(pen, "setBrand", String.class);
        requirePublicMethod(pen, "getColor");
        requirePublicMethod(pen, "setColor", String.class);
        requirePublicMethod(pen, "getWeightInGrams");
        requirePublicMethod(pen, "setWeightInGrams", double.class);

        Object object = construct(pen,
                new Class<?>[]{String.class, String.class, double.class}, "Pilot", "Black", 20.0);
        String details = String.valueOf(requirePublicMethod(pen, "toString").invoke(object));
        assertTrue(details.contains("Pilot") && details.contains("Black") && details.contains("20.0"),
                "Pen.toString() should include brand, color, and weight.");
        requirePublicMethod(pen, "setBrand", String.class).invoke(object, "Uni");
        requirePublicMethod(pen, "setColor", String.class).invoke(object, "Blue");
        requirePublicMethod(pen, "setWeightInGrams", double.class).invoke(object, 21.5);
        assertEquals("Uni", requirePublicMethod(pen, "getBrand").invoke(object), "Pen brand getter/setter must work.");
        assertEquals("Blue", requirePublicMethod(pen, "getColor").invoke(object), "Pen color getter/setter must work.");
        assertEquals(21.5, requirePublicMethod(pen, "getWeightInGrams").invoke(object), "Pen weight getter/setter must work.");
        String writeOutput = captureWrite(object).toLowerCase();
        assertTrue(writeOutput.contains("writ") && writeOutput.contains("pen"),
                "Pen.write() should print a message about writing with a pen.");
    }

    @Test
    @DisplayName("Ballpen extends Pen and declares only its pointSize field")
    void testBallpenInheritanceAndMembers() throws Exception {
        Class<?> pen = requireClass("Pen");
        Class<?> ballpen = requireClass("Ballpen");
        assertPublicClass(ballpen);
        assertEquals(pen, ballpen.getSuperclass(), "Ballpen must extend Pen.");
        requirePrivateField(ballpen, "pointSize", double.class);
        assertFalse(Arrays.stream(ballpen.getDeclaredFields()).anyMatch(field ->
                        Set.of("brand", "color", "weightInGrams").contains(field.getName())),
                "Ballpen must inherit brand, color, and weightInGrams instead of redeclaring them.");
        requirePublicConstructor(ballpen, String.class, String.class, double.class, double.class);
        requirePublicMethod(ballpen, "getPointSize");
        requirePublicMethod(ballpen, "setPointSize", double.class);
        Object sample = construct(ballpen, new Class<?>[]{String.class, String.class, double.class, double.class}, "Pilot", "Black", 20.0, 1.0);
        requirePublicMethod(ballpen, "setPointSize", double.class).invoke(sample, 0.7);
        assertEquals(0.7, requirePublicMethod(ballpen, "getPointSize").invoke(sample), "Ballpen pointSize getter/setter must work.");
        requirePublicMethod(ballpen, "write");
        requirePublicMethod(ballpen, "toString");
    }

    @Test
    @DisplayName("Marker extends Pen and has a private permanent field with accessors")
    void testMarkerInheritanceAndMembers() throws Exception {
        Class<?> pen = requireClass("Pen");
        Class<?> marker = requireClass("Marker");
        assertPublicClass(marker);
        assertEquals(pen, marker.getSuperclass(), "Marker must extend Pen.");
        requirePrivateField(marker, "permanent", boolean.class);
        requirePublicConstructor(marker, String.class, String.class, double.class, boolean.class);
        requireAnyPublicNoArgMethod(marker, "getPermanent", "isPermanent");
        requirePublicMethod(marker, "setPermanent", boolean.class);
        Object sample = construct(marker, new Class<?>[]{String.class, String.class, double.class, boolean.class}, "Pentel", "Red", 35.0, true);
        requirePublicMethod(marker, "setPermanent", boolean.class).invoke(sample, false);
        assertEquals(false, requireAnyPublicNoArgMethod(marker, "getPermanent", "isPermanent").invoke(sample),
                "Marker permanent getter/setter must work.");
        requirePublicMethod(marker, "write");
        requirePublicMethod(marker, "toString");
    }

    @Test
    @DisplayName("Pencil extends Pen and has a private hardness field with accessors")
    void testPencilInheritanceAndMembers() throws Exception {
        Class<?> pen = requireClass("Pen");
        Class<?> pencil = requireClass("Pencil");
        assertPublicClass(pencil);
        assertEquals(pen, pencil.getSuperclass(), "Pencil must extend Pen.");
        requirePrivateField(pencil, "hardness", String.class);
        requirePublicConstructor(pencil, String.class, String.class, double.class, String.class);
        requirePublicMethod(pencil, "getHardness");
        requirePublicMethod(pencil, "setHardness", String.class);
        Object sample = construct(pencil, new Class<?>[]{String.class, String.class, double.class, String.class}, "Mongol", "Yellow", 10.0, "2B");
        requirePublicMethod(pencil, "setHardness", String.class).invoke(sample, "HB");
        assertEquals("HB", requirePublicMethod(pencil, "getHardness").invoke(sample), "Pencil hardness getter/setter must work.");
        requirePublicMethod(pencil, "write");
        requirePublicMethod(pencil, "toString");
    }

    @Test
    @DisplayName("Each pen type overrides write() with a type-specific message")
    void testWriteMessages() throws Exception {
        Object pen = construct(requireClass("Pen"),
                new Class<?>[]{String.class, String.class, double.class}, "Generic", "Blue", 15.0);
        Object ballpen = construct(requireClass("Ballpen"),
                new Class<?>[]{String.class, String.class, double.class, double.class}, "Pilot", "Black", 20.0, 1.0);
        Object marker = construct(requireClass("Marker"),
                new Class<?>[]{String.class, String.class, double.class, boolean.class}, "Pentel", "Red", 35.0, true);
        Object pencil = construct(requireClass("Pencil"),
                new Class<?>[]{String.class, String.class, double.class, String.class}, "Mongol", "Yellow", 10.0, "2B");

        String baseMessage = captureWrite(pen).toLowerCase();
        String ballpenMessage = captureWrite(ballpen).toLowerCase();
        String markerMessage = captureWrite(marker).toLowerCase();
        String pencilMessage = captureWrite(pencil).toLowerCase();

        assertTrue(ballpenMessage.contains("writ") && ballpenMessage.contains("ballpen")
                        && !ballpenMessage.equals(baseMessage),
                "Ballpen.write() should print a writing message specific to a ballpen.");
        assertTrue(markerMessage.contains("writ") && markerMessage.contains("marker")
                        && !markerMessage.equals(baseMessage),
                "Marker.write() should print a writing message specific to a marker.");
        assertTrue(pencilMessage.contains("writ") && pencilMessage.contains("pencil")
                        && !pencilMessage.equals(baseMessage),
                "Pencil.write() should print a writing message specific to a pencil.");
    }

    @Test
    @DisplayName("Each child toString() includes inherited and class-specific details")
    void testChildToStringDetails() throws Exception {
        Object ballpen = construct(requireClass("Ballpen"),
                new Class<?>[]{String.class, String.class, double.class, double.class}, "Pilot", "Black", 20.0, 1.0);
        Object marker = construct(requireClass("Marker"),
                new Class<?>[]{String.class, String.class, double.class, boolean.class}, "Pentel", "Red", 35.0, true);
        Object pencil = construct(requireClass("Pencil"),
                new Class<?>[]{String.class, String.class, double.class, String.class}, "Mongol", "Yellow", 10.0, "2B");

        String ballpenText = String.valueOf(ballpen);
        assertTrue(ballpenText.contains("Ballpen") && ballpenText.contains("Pilot") && ballpenText.contains("Black")
                        && ballpenText.contains("20.0") && ballpenText.contains("1.0"),
                "Ballpen.toString() must include its type, inherited details, and point size.");

        String markerText = String.valueOf(marker);
        assertTrue(markerText.contains("Marker") && markerText.contains("Pentel") && markerText.contains("Red")
                        && markerText.contains("35.0") && markerText.toLowerCase().contains("yes"),
                "Marker.toString() must include its type, inherited details, and permanent status.");

        String pencilText = String.valueOf(pencil);
        assertTrue(pencilText.contains("Pencil") && pencilText.contains("Mongol") && pencilText.contains("Yellow")
                        && pencilText.contains("10.0") && pencilText.contains("2B"),
                "Pencil.toString() must include its type, inherited details, and hardness.");
    }

    @Test
    @DisplayName("Child constructors and toString() use the required superclass calls")
    void testSuperclassCallsInSource() throws Exception {
        for (String className : new String[]{"Ballpen", "Marker", "Pencil"}) {
            String source = readSource(className);
            assertTrue(Pattern.compile("(?s)public\\s+" + className + "\\s*\\([^)]*\\)\\s*\\{\\s*super\\s*\\(")
                            .matcher(source).find(),
                    className + " constructor must call super(...) to initialize inherited pen fields.");
            assertTrue(Pattern.compile("\\bsuper\\s*\\.\\s*toString\\s*\\(")
                            .matcher(source).find(),
                    className + ".toString() must use super.toString() to include inherited details.");
        }
    }

    @Test
    @DisplayName("Main creates and displays Ballpen, Marker, and Pencil, then calls write()")
    void testMainOutput() throws Exception {
        String output = runMain();
        assertNotNull(output);
        assertTrue(output.contains("Ballpen") && output.contains("Pilot") && output.contains("Black")
                        && output.contains("20.0") && output.contains("1.0"),
                "Main should print the Ballpen type, inherited details, and point size.");
        assertTrue(output.contains("Marker") && output.contains("Pentel") && output.contains("Red")
                        && output.contains("35.0") && output.toLowerCase().contains("yes"),
                "Main should print the Marker details.");
        assertTrue(output.contains("Pencil") && output.contains("Mongol") && output.contains("Yellow")
                        && output.contains("10.0") && output.contains("2B"),
                "Main should print the Pencil details.");
        long writingMessages = Pattern.compile("(?i)\\bwrit\\w*\\b").matcher(output).results().count();
        assertTrue(writingMessages >= 3, "Main should call write() for the Ballpen, Marker, and Pencil.");
    }
}
