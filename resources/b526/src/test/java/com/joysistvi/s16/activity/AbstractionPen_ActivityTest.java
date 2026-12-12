package com.joysistvi.s16.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("S16 Abstraction with Pen Test Suite")
public class AbstractionPen_ActivityTest {
    private static final String PKG = "com.joysistvi.s16.activity.";
    private static final Path SRC = Path.of("src/main/java/com/joysistvi/s16/activity");

    private Class<?> type(String name) {
        try {
            return Class.forName(PKG + name);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("Required class or interface " + name
                    + " was not found in package com.joysistvi.s16.activity.", e);
        }
    }

    private Method method(Class<?> c, String name, Class<?>... args) {
        try {
            return c.getMethod(name, args);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Missing public method " + c.getSimpleName() + "." + name + ".", e);
        }
    }

    private Object make(Class<?> c, Class<?>[] signature, Object... values) throws Exception {
        try {
            return c.getConstructor(signature).newInstance(values);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Missing required public constructor in " + c.getSimpleName() + ".", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError(c.getSimpleName() + " constructor failed.", e.getCause());
        }
    }

    private String capture(ThrowingAction action) throws Exception {
        PrintStream saved = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            action.run();
            output.flush();
            return bytes.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(saved);
        }
    }

    private void has(String output, String expected, String reason) {
        assertTrue(output.contains(expected), reason + " Expected: " + expected);
    }

    private String source(String name) throws Exception {
        Path path = SRC.resolve(name + ".java");
        assertTrue(Files.isRegularFile(path), "Required source file is missing: " + path + ".");
        return Files.readString(path, StandardCharsets.UTF_8)
                .replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)//.*$", " ");
    }

    private void override(String name, String method) throws Exception {
        String regex = "@Override\\s+public\\s+void\\s+" + Pattern.quote(method) + "\\s*\\(\\s*\\)";
        assertTrue(Pattern.compile(regex).matcher(source(name)).find(),
                name + "." + method + "() must use @Override.");
    }

    @Test
    @DisplayName("Pen is abstract and keeps shared methods and write overloads")
    void abstractPenAndOverloads() throws Exception {
        Class<?> pen = type("Pen");
        assertTrue(Modifier.isAbstract(pen.getModifiers()), "Pen must be abstract.");
        assertTrue(Modifier.isAbstract(method(pen, "write").getModifiers()), "Pen.write() must be abstract.");
        assertFalse(hasMethodDeclared(pen, "refill"), "Remove refill() from Pen; declare it in Refillable.");
        method(pen, "getBrand"); method(pen, "setBrand", String.class);
        method(pen, "getColor"); method(pen, "setColor", String.class);
        method(pen, "getWeightInGrams"); method(pen, "setWeightInGrams", double.class);
        method(pen, "prepareToWrite"); method(pen, "store");
        Method one = method(pen, "write", String.class);
        Method two = method(pen, "write", String.class, String.class);
        Object ballpen = make(type("Ballpen"),
                new Class<?>[]{String.class, String.class, double.class, double.class},
                "Pilot", "Black", 20.0, 1.0);
        assertEquals("Writing \"Hello\" with a pen.", capture(() -> one.invoke(ballpen, "Hello")).trim());
        assertEquals("Writing \"Hello\" in Blue ink with a pen.",
                capture(() -> two.invoke(ballpen, "Hello", "Blue")).trim());
        assertEquals("Storing the pen in the pencil case.",
                capture(() -> method(pen, "store").invoke(ballpen)).trim());
        for (String child : new String[]{"Ballpen", "Marker", "Pencil"}) {
            assertFalse(hasMethodDeclared(type(child), "write", String.class),
                    child + " should inherit write(String) from Pen.");
            assertFalse(hasMethodDeclared(type(child), "write", String.class, String.class),
                    child + " should inherit write(String, String) from Pen.");
        }
    }

    @Test
    @DisplayName("Interfaces declare the required constants and implemented types")
    void interfacesAndImplementations() throws Exception {
        Class<?> refillable = type("Refillable");
        Class<?> clickable = type("Clickable");
        assertTrue(refillable.isInterface(), "Refillable must be an interface.");
        assertTrue(clickable.isInterface(), "Clickable must be an interface.");
        var maxRefills = refillable.getField("MAX_REFILLS");
        assertEquals(5, maxRefills.getInt(null));
        assertTrue(Modifier.isPublic(maxRefills.getModifiers()) && Modifier.isStatic(maxRefills.getModifiers())
                        && Modifier.isFinal(maxRefills.getModifiers()),
                "MAX_REFILLS must be a public static final interface constant.");
        var clickSound = clickable.getField("CLICK_SOUND");
        assertEquals("Click!", clickSound.get(null));
        assertTrue(Modifier.isPublic(clickSound.getModifiers()) && Modifier.isStatic(clickSound.getModifiers())
                        && Modifier.isFinal(clickSound.getModifiers()),
                "CLICK_SOUND must be a public static final interface constant.");
        method(refillable, "refill");
        method(clickable, "click");
        assertTrue(refillable.isAssignableFrom(type("Ballpen")));
        assertTrue(clickable.isAssignableFrom(type("Ballpen")));
        assertTrue(refillable.isAssignableFrom(type("Marker")));
        assertTrue(refillable.isAssignableFrom(type("Pencil")));
        assertFalse(clickable.isAssignableFrom(type("Marker")));
        assertFalse(clickable.isAssignableFrom(type("Pencil")));
    }

    @Test
    @DisplayName("All child classes override required methods and print their behavior")
    void childMethods() throws Exception {
        String[] names = {"Ballpen", "Marker", "Pencil"};
        Class<?>[][] signatures = {
                {String.class, String.class, double.class, double.class},
                {String.class, String.class, double.class, boolean.class},
                {String.class, String.class, double.class, String.class}
        };
        Object[][] values = {
                {"Pilot", "Black", 20.0, 1.0},
                {"Pentel", "Red", 35.0, true},
                {"Mongol", "Yellow", 10.0, "2B"}
        };
        String[][] messages = {
                {"Writing smoothly with a ballpen.", "Replacing the ballpen ink refill.", "Clicking the ballpen to extend the tip."},
                {"Writing boldly with a marker.", "Refilling the marker ink.", "Removing the marker cap."},
                {"Writing with a pencil.", "Replacing the pencil lead.", "Sharpening the pencil."}
        };
        for (int i = 0; i < names.length; i++) {
            Class<?> child = type(names[i]);
            assertEquals(type("Pen"), child.getSuperclass(), names[i] + " must extend Pen.");
            Object object = make(child, signatures[i], values[i]);
            String[] required = {"write", "refill", "prepareToWrite"};
            for (int j = 0; j < required.length; j++) {
                String methodName = required[j];
                String expectedMessage = messages[i][j];
                assertTrue(hasMethodDeclared(child, methodName), names[i] + " must implement " + methodName + "().");
                override(names[i], methodName);
                assertEquals(expectedMessage, capture(() -> method(child, methodName).invoke(object)).trim(),
                        names[i] + "." + methodName + "() message is incorrect.");
            }
            assertTrue(String.valueOf(object).contains(String.valueOf(values[i][0])),
                    names[i] + ".toString() should include its brand.");
        }
    }

    @Test
    @DisplayName("Ballpen implements Clickable using CLICK_SOUND")
    void ballpenClick() throws Exception {
        Object ballpen = make(type("Ballpen"),
                new Class<?>[]{String.class, String.class, double.class, double.class},
                "Pilot", "Black", 20.0, 1.0);
        override("Ballpen", "click");
        assertEquals("Click! The ballpen tip comes out.",
                capture(() -> method(type("Ballpen"), "click").invoke(ballpen)).trim());
        assertTrue(source("Ballpen").contains("CLICK_SOUND"),
                "Ballpen.click() must use the CLICK_SOUND constant.");
    }

    @Test
    @DisplayName("Main helper methods demonstrate Pen and interface polymorphism")
    void helperMethodsAndMain() throws Exception {
        Class<?> penType = type("Pen");
        Class<?> refillableType = type("Refillable");
        Class<?> clickableType = type("Clickable");
        Class<?> main = type("Main");
        Method testPen = method(main, "testPen", penType);
        Method testRefillable = method(main, "testRefillable", refillableType);
        Method testClickable = method(main, "testClickable", clickableType);
        Object[] pens = {
                make(type("Ballpen"), new Class<?>[]{String.class, String.class, double.class, double.class}, "Pilot", "Black", 20.0, 1.0),
                make(type("Marker"), new Class<?>[]{String.class, String.class, double.class, boolean.class}, "Pentel", "Red", 35.0, true),
                make(type("Pencil"), new Class<?>[]{String.class, String.class, double.class, String.class}, "Mongol", "Yellow", 10.0, "2B")
        };
        String[][] messages = {
                {"Writing smoothly with a ballpen.", "Clicking the ballpen to extend the tip.", "Replacing the ballpen ink refill."},
                {"Writing boldly with a marker.", "Removing the marker cap.", "Refilling the marker ink."},
                {"Writing with a pencil.", "Sharpening the pencil.", "Replacing the pencil lead."}
        };
        for (int i = 0; i < pens.length; i++) {
            Object p = pens[i];
            String output = capture(() -> testPen.invoke(null, p));
            has(output, String.valueOf(p), "testPen(Pen) must print the object.");
            has(output, messages[i][0], "testPen(Pen) must call write().");
            has(output, messages[i][1], "testPen(Pen) must call prepareToWrite().");
            has(output, "Storing the pen in the pencil case.", "testPen(Pen) must call store().");
            String refill = capture(() -> testRefillable.invoke(null, p));
            has(refill, messages[i][2], "testRefillable(Refillable) must call refill().");
            has(refill, "Maximum refills: 5", "Print the Refillable.MAX_REFILLS constant.");
        }
        assertEquals("Click! The ballpen tip comes out.",
                capture(() -> testClickable.invoke(null, pens[0])).trim());

        Method entry = method(main, "main", String[].class);
        assertTrue(Modifier.isStatic(entry.getModifiers()), "Main.main(String[]) must be static.");
        assertTrue(source("Main").contains("Refillable.MAX_REFILLS"),
                "testRefillable() must use Refillable.MAX_REFILLS rather than a literal value.");
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
            Thread t = new Thread(task, "student-main-check"); t.setDaemon(true); return t;
        });
        PrintStream saved = System.out;
        String output;
        try {
            output = executor.submit(() -> capture(() -> entry.invoke(null, (Object) new String[]{})))
                    .get(10, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new AssertionError("Main.main() did not finish within 10 seconds; it should not wait for terminal input.", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) throw ex;
            if (cause instanceof Error err) throw err;
            throw new AssertionError("Main.main() failed.", cause);
        } finally {
            executor.shutdownNow();
            System.setOut(saved);
        }
        for (String expected : new String[]{
                "Pilot", "Point Size", "Writing smoothly with a ballpen.",
                "Pentel", "Permanent", "Writing boldly with a marker.",
                "Mongol", "Hardness", "Writing with a pencil.",
                "Replacing the ballpen ink refill.", "Refilling the marker ink.", "Replacing the pencil lead.",
                "Maximum refills: 5", "Click! The ballpen tip comes out.",
                "Writing \"Hello\" with a pen.", "Writing \"Hello\" in Blue ink with a pen."
        }) has(output, expected, "Main output is missing required behavior.");
    }

    private boolean hasMethodDeclared(Class<?> type, String name, Class<?>... args) {
        try { type.getDeclaredMethod(name, args); return true; }
        catch (NoSuchMethodException ignored) { return false; }
    }

    @FunctionalInterface
    private interface ThrowingAction { void run() throws Exception; }
}
