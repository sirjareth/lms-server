package com.joysistvi.s17.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Scanner;
import java.util.concurrent.*;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("S17 Conditional To-Do List Manager Test Suite")
public class TodoManager_ActivityTest {
    private Class<?> todoManager() {
        try {
            return Class.forName("com.joysistvi.s17.activity.TodoManager");
        } catch (ClassNotFoundException e) {
            throw new AssertionError("TodoManager was not found in package com.joysistvi.s17.activity. Check the package and filename.", e);
        }
    }

    private Field field(String name) {
        try {
            Field field = todoManager().getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new AssertionError("TodoManager must declare the static field " + name + ".", e);
        }
    }

    private Method method(String name, Class<?>... parameters) {
        try {
            return todoManager().getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Missing public method TodoManager." + name + ".", e);
        }
    }

    private void clearTaskList() throws Exception {
        Object value = field("tasks").get(null);
        if (value instanceof ArrayList<?> list) {
            list.clear();
        } else {
            throw new AssertionError("tasks must be an ArrayList<String>.");
        }
    }

    private String run(String input) throws Exception {
        Field scannerField = field("scanner");
        scannerField.set(null, new Scanner(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8))));
        clearTaskList();
        Method main = method("main", String[].class);
        assertTrue(Modifier.isStatic(main.getModifiers()), "TodoManager.main(String[]) must be static.");

        PrintStream savedOut = System.out;
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "todo-manager-check");
            thread.setDaemon(true);
            return thread;
        });
        try {
            return executor.submit(() -> {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    try {
                        main.invoke(null, (Object) new String[]{});
                    } catch (InvocationTargetException e) {
                        throw new AssertionError("TodoManager.main() failed.", e.getCause());
                    }
                    capture.flush();
                    return bytes.toString(StandardCharsets.UTF_8);
                } finally {
                    System.setOut(savedOut);
                }
            }).get(5, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new AssertionError("The menu did not exit after choice 0. Make sure your loop ends when the user selects 0.", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) throw exception;
            if (cause instanceof Error error) throw error;
            throw new AssertionError("TodoManager.main() failed.", cause);
        } finally {
            executor.shutdownNow();
            System.setOut(savedOut);
        }
    }

    @Test
    @DisplayName("Declares required static fields and menu/task methods")
    void requiredStructure() throws Exception {
        Class<?> c = todoManager();
        assertTrue(Modifier.isPublic(c.getModifiers()), "TodoManager must be public.");

        Field scanner = field("scanner");
        assertEquals(Scanner.class, scanner.getType(), "scanner must have type Scanner.");
        assertTrue(Modifier.isStatic(scanner.getModifiers()), "scanner must be static.");

        Field tasks = field("tasks");
        assertTrue(Modifier.isStatic(tasks.getModifiers()), "tasks must be static.");
        assertEquals(ArrayList.class, tasks.getType(), "tasks must have type ArrayList.");
        Type generic = tasks.getGenericType();
        assertTrue(generic instanceof ParameterizedType, "Declare tasks as ArrayList<String>.");
        assertEquals(String.class, ((ParameterizedType) generic).getActualTypeArguments()[0],
                "Declare tasks as ArrayList<String>.");

        Method input = method("getInput", String.class);
        assertTrue(Modifier.isStatic(input.getModifiers()), "getInput(String) must be static.");
        assertEquals(int.class, input.getReturnType(), "getInput(String) must return int.");
        for (String name : new String[]{"showMenu", "addTask", "viewTasks", "updateTask", "removeTask", "clearTasks"}) {
            Method operation = method(name);
            assertTrue(Modifier.isStatic(operation.getModifiers()), name + "() must be static.");
            assertEquals(void.class, operation.getReturnType(), name + "() must return void.");
        }
    }

    @Test
    @DisplayName("Adds, displays, and updates tasks using one-based task numbers")
    void addViewUpdate() throws Exception {
        String output = run("1\nBuy milk\n2\n3\n1\nBuy bread\n2\n0\n");
        assertTrue(output.contains("Buy milk"), "The added task should appear when the list is viewed.");
        assertTrue(output.contains("Buy bread"), "The updated task text should appear.");
        boolean updatedTaskIsNumberedFirst = Pattern.compile("(?im)^.*\\b1\\b.*\\bBuy\\s+bread\\b.*$")
                .matcher(output).find();
        assertTrue(updatedTaskIsNumberedFirst,
                "Updated task 1 should be displayed with number 1; the separator and surrounding labels may vary.");
        assertTrue(output.contains("Task added."), "The add operation should confirm its result.");
        assertTrue(output.contains("Task updated."), "The update operation should confirm its result.");
    }

    @Test
    @DisplayName("Rejects invalid task numbers and removes an existing task")
    void invalidIndexesAndRemove() throws Exception {
        String output = run("1\nFinish lesson\n3\n9\n4\n9\n2\n4\n1\n2\n0\n");
        assertTrue(count(output, "Invalid task number.") >= 2,
                "Update and remove must each reject a task number that does not exist.");
        assertTrue(output.contains("Finish lesson"), "The valid task should remain after invalid operations.");
        assertTrue(output.contains("No tasks yet."), "Viewing after the final task is removed should show an empty-list message.");
        assertTrue(output.contains("Task removed."), "Removing a valid task should confirm the result.");
    }

    @Test
    @DisplayName("Clears the task list and reports when it is empty")
    void clearAndEmptyList() throws Exception {
        String output = run("1\nTask one\n1\nTask two\n5\n2\n0\n");
        assertTrue(output.contains("No tasks yet."), "Viewing after clearing should report an empty list.");
        assertFalse(Pattern.compile("(?m)^\\s*\\d+[.)]?\\s+Task (one|two)\\s*$").matcher(output).find(),
                "Tasks must not appear in the list after clearTasks().");
    }

    @Test
    @DisplayName("Reprompts on nonnumeric input and rejects an unknown menu choice")
    void invalidInputAndMenuChoice() throws Exception {
        String output = run("abc\n9\n0\n");
        assertTrue(output.contains("Invalid Input. Please enter a number."),
                "getInput() should reject nonnumeric input and ask again.");
        assertTrue(output.contains("Invalid choice. Please try again."),
                "The menu should reject choices outside 0 through 5.");
        assertTrue(output.contains("Exiting TodoManager. Goodbye!"),
                "Choice 0 should exit the program with the required message.");
    }

    private int count(String text, String token) {
        int occurrences = 0;
        int from = 0;
        while ((from = text.indexOf(token, from)) >= 0) {
            occurrences++;
            from += token.length();
        }
        return occurrences;
    }
}
