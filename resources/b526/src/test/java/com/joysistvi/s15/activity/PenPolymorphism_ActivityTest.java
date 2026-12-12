package com.joysistvi.s15.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("S15 Polymorphism with Pen Test Suite")
public class PenPolymorphism_ActivityTest {
    private static final String PACKAGE_NAME = "com.joysistvi.s15.activity.";
    private static final Path SOURCE_ROOT = Path.of("src/main/java/com/joysistvi/s15/activity");

    private Class<?> requireClass(String className) {
        try {
            return Class.forName(PACKAGE_NAME + className);
        } catch (ClassNotFoundException error) {
            throw new AssertionError(
                    "Required class not found: " + className + ". Check the package and class name; expected package com.joysistvi.s15.activity.",
                    error
            );
        }
    }

    private Method requirePublicMethod(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            return type.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException error) {
            throw new AssertionError("Missing required public method: " + type.getSimpleName() + "." + name + ".", error);
        }
    }

    private Method requireOverride(Class<?> childClass, String methodName) {
        Method method;
        try {
            method = childClass.getDeclaredMethod(methodName);
        } catch (NoSuchMethodException error) {
            throw new AssertionError(childClass.getSimpleName() + " must override " + methodName + "().", error);
        }
        assertTrue(Modifier.isPublic(method.getModifiers()), childClass.getSimpleName() + "." + methodName + "() must be public.");
        assertEquals(void.class, method.getReturnType(), childClass.getSimpleName() + "." + methodName + "() must return void.");
        return method;
    }

    private Object construct(Class<?> type, Class<?>[] parameterTypes, Object... values) throws Exception {
        Constructor<?> constructor;
        try {
            constructor = type.getConstructor(parameterTypes);
        } catch (NoSuchMethodException error) {
            throw new AssertionError("Required public constructor is missing for " + type.getSimpleName() + ".", error);
        }
        try {
            return constructor.newInstance(values);
        } catch (InvocationTargetException error) {
            throw new AssertionError(type.getSimpleName() + " constructor failed.", error.getCause());
        }
    }

    private String captureOutput(ThrowingAction action) throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
            capture.flush();
            return captured.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(originalOut);
        }
    }

    private String runMain() throws Exception {
        Class<?> mainClass = requireClass("Main");
        Method mainMethod = requirePublicMethod(mainClass, "main", String[].class);
        assertTrue(Modifier.isStatic(mainMethod.getModifiers()), "Main.main(String[]) must be static.");
        PrintStream originalOut = System.out;
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "student-main-check");
            thread.setDaemon(true);
            return thread;
        });
        try {
            return executor.submit(() -> captureOutput(() -> mainMethod.invoke(null, (Object) new String[]{})))
                    .get(10, TimeUnit.SECONDS);
        } catch (TimeoutException error) {
            throw new AssertionError(
                    "Main.main() did not finish within 10 seconds. It should not wait for terminal input or loop forever.",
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

    private void assertHasOverrideAnnotation(String source, String methodName, String className) {
        String withoutComments = source
                .replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)//.*$", " ");
        String pattern = "@Override\\s+public\\s+void\\s+" + Pattern.quote(methodName) + "\\s*\\(\\s*\\)";
        assertTrue(Pattern.compile(pattern).matcher(withoutComments).find(),
                className + "." + methodName + "() must use @Override.");
    }

    @Test
    @DisplayName("Pen provides the default behaviors and both overloaded write methods")
    void testPenMethodsAndOverloads() throws Exception {
        Class<?> penClass = requireClass("Pen");
        Object pen = construct(penClass,
                new Class<?>[]{String.class, String.class, double.class}, "Generic", "Blue", 18.0);

        assertEquals("Refilling the pen.", captureOutput(() -> requirePublicMethod(penClass, "refill").invoke(pen)).trim(),
                "Pen.refill() should print the default refill message.");
        assertEquals("Preparing the pen to write.", captureOutput(() -> requirePublicMethod(penClass, "prepareToWrite").invoke(pen)).trim(),
                "Pen.prepareToWrite() should print the default preparation message.");

        Method writeText = requirePublicMethod(penClass, "write", String.class);
        Method writeTextAndColor = requirePublicMethod(penClass, "write", String.class, String.class);
        assertEquals("Writing \"Hello\" with a pen.",
                captureOutput(() -> writeText.invoke(pen, "Hello")).trim(),
                "write(String) should print the text with the pen.");
        assertEquals("Writing \"Hello\" in Blue ink with a pen.",
                captureOutput(() -> writeTextAndColor.invoke(pen, "Hello", "Blue")).trim(),
                "write(String, String) should include the selected ink color.");
    }

    @Test
    @DisplayName("Ballpen, Marker, and Pencil override write(), refill(), and prepareToWrite()")
    void testChildOverrides() throws Exception {
        Class<?> penClass = requireClass("Pen");
        String[][] childNames = {{"Ballpen"}, {"Marker"}, {"Pencil"}};
        String[] writeMessages = {
                "Writing smoothly with a ballpen.",
                "Writing boldly with a marker.",
                "Writing with a pencil."
        };
        String[] refillMessages = {
                "Replacing the ballpen ink refill.",
                "Refilling the marker ink.",
                "Replacing the pencil lead."
        };
        String[] preparationMessages = {
                "Clicking the ballpen to extend the tip.",
                "Removing the marker cap.",
                "Sharpening the pencil."
        };
        Class<?>[] childClasses = {
                requireClass("Ballpen"), requireClass("Marker"), requireClass("Pencil")
        };
        Class<?>[][] constructorTypes = {
                {String.class, String.class, double.class, double.class},
                {String.class, String.class, double.class, boolean.class},
                {String.class, String.class, double.class, String.class}
        };
        Object[][] constructorValues = {
                {"Pilot", "Black", 20.0, 1.0},
                {"Pentel", "Red", 35.0, true},
                {"Mongol", "Yellow", 10.0, "2B"}
        };
        String[] simpleNames = {"Ballpen", "Marker", "Pencil"};

        for (int i = 0; i < childClasses.length; i++) {
            Class<?> childClass = childClasses[i];
            assertTrue(Modifier.isPublic(childClass.getModifiers()), "Declare " + simpleNames[i] + " as a public class.");
            assertEquals(penClass, childClass.getSuperclass(), simpleNames[i] + " must extend Pen.");
            Object child = construct(childClass, constructorTypes[i], constructorValues[i]);

            requireOverride(childClass, "write");
            requireOverride(childClass, "refill");
            requireOverride(childClass, "prepareToWrite");

            assertHasOverrideAnnotation(readSource(simpleNames[i]), "write", simpleNames[i]);
            assertHasOverrideAnnotation(readSource(simpleNames[i]), "refill", simpleNames[i]);
            assertHasOverrideAnnotation(readSource(simpleNames[i]), "prepareToWrite", simpleNames[i]);

            assertEquals(writeMessages[i], captureOutput(() -> requirePublicMethod(childClass, "write").invoke(child)).trim(),
                    simpleNames[i] + ".write() message is missing or incorrect.");
            assertEquals(refillMessages[i], captureOutput(() -> requirePublicMethod(childClass, "refill").invoke(child)).trim(),
                    simpleNames[i] + ".refill() message is missing or incorrect.");
            assertEquals(preparationMessages[i], captureOutput(() -> requirePublicMethod(childClass, "prepareToWrite").invoke(child)).trim(),
                    simpleNames[i] + ".prepareToWrite() message is missing or incorrect.");

            assertFalse(hasDeclaredMethod(childClass, "write", String.class),
                    simpleNames[i] + " should inherit write(String) instead of overriding it.");
            assertFalse(hasDeclaredMethod(childClass, "write", String.class, String.class),
                    simpleNames[i] + " should inherit write(String, String) instead of overriding it.");
        }
    }

    private boolean hasDeclaredMethod(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            type.getDeclaredMethod(name, parameterTypes);
            return true;
        } catch (NoSuchMethodException expected) {
            return false;
        }
    }

    @Test
    @DisplayName("testPen(Pen) uses runtime dispatch for each kind of pen")
    void testPenMethodDispatchesToActualObject() throws Exception {
        Class<?> penClass = requireClass("Pen");
        Class<?> mainClass = requireClass("Main");
        Method testPen = requirePublicMethod(mainClass, "testPen", penClass);
        assertTrue(Modifier.isStatic(testPen.getModifiers()), "Main.testPen(Pen) must be static.");
        assertEquals(void.class, testPen.getReturnType(), "Main.testPen(Pen) must return void.");

        Object[] pens = {
                construct(penClass, new Class<?>[]{String.class, String.class, double.class}, "Generic", "Blue", 18.0),
                construct(requireClass("Ballpen"), new Class<?>[]{String.class, String.class, double.class, double.class}, "Pilot", "Black", 20.0, 1.0),
                construct(requireClass("Marker"), new Class<?>[]{String.class, String.class, double.class, boolean.class}, "Pentel", "Red", 35.0, true),
                construct(requireClass("Pencil"), new Class<?>[]{String.class, String.class, double.class, String.class}, "Mongol", "Yellow", 10.0, "2B")
        };
        String[] expectedMessages = {
                "Writing with a pen.", "Refilling the pen.", "Preparing the pen to write.",
                "Writing smoothly with a ballpen.", "Replacing the ballpen ink refill.", "Clicking the ballpen to extend the tip.",
                "Writing boldly with a marker.", "Refilling the marker ink.", "Removing the marker cap.",
                "Writing with a pencil.", "Replacing the pencil lead.", "Sharpening the pencil."
        };

        for (Object pen : pens) {
            String output;
            try {
                output = captureOutput(() -> testPen.invoke(null, pen));
            } catch (InvocationTargetException error) {
                throw new AssertionError("testPen(Pen) failed for " + pen.getClass().getSimpleName() + ".", error.getCause());
            }
            assertTrue(output.contains(String.valueOf(pen)),
                    "testPen(Pen) should print the supplied pen object.");
            for (String expected : expectedMessagesFor(pen, expectedMessages)) {
                assertTrue(output.contains(expected),
                        "testPen(Pen) should call the supplied object's overridden methods; expected: " + expected);
            }
        }
    }

    private String[] expectedMessagesFor(Object pen, String[] allMessages) {
        String name = pen.getClass().getSimpleName();
        int start = switch (name) {
            case "Pen" -> 0;
            case "Ballpen" -> 3;
            case "Marker" -> 6;
            case "Pencil" -> 9;
            default -> throw new AssertionError("Unexpected pen class: " + name);
        };
        return new String[]{allMessages[start], allMessages[start + 1], allMessages[start + 2]};
    }

    @Test
    @DisplayName("Main displays all four objects and demonstrates the overloaded methods")
    void testMainOutput() throws Exception {
        String output = runMain();
        String[] requiredOutput = {
                "Generic", "Blue", "18.0", "Writing with a pen.", "Refilling the pen.", "Preparing the pen to write.",
                "Pilot", "Black", "Point Size", "1.0", "Writing smoothly with a ballpen.",
                "Replacing the ballpen ink refill.", "Clicking the ballpen to extend the tip.",
                "Pentel", "Red", "Permanent", "Yes", "Writing boldly with a marker.",
                "Refilling the marker ink.", "Removing the marker cap.",
                "Mongol", "Yellow", "Hardness", "2B", "Writing with a pencil.",
                "Replacing the pencil lead.", "Sharpening the pencil.",
                "Writing \"Hello\" with a pen.", "Writing \"Hello\" in Blue ink with a pen."
        };
        for (String required : requiredOutput) {
            assertTrue(output.contains(required), "Main output is missing required content: " + required);
        }
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }
}

