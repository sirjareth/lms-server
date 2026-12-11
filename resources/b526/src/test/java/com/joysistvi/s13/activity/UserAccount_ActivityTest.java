package com.joysistvi.s13.activity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("S13 UserAccount Encapsulation Test Suite")
public class UserAccount_ActivityTest {

    private Class<?> requireClass(String className) {
        try {
            return Class.forName("com.joysistvi.s13.activity." + className);
        } catch (ClassNotFoundException error) {
            throw new AssertionError(
                    "Required class not found: " + className
                            + ". Check its package and class name: com.joysistvi.s13.activity." + className,
                    error
            );
        }
    }

    private Method requirePublicMethod(Class<?> type, String methodName, Class<?>... parameterTypes) {
        try {
            return type.getMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException error) {
            throw new AssertionError(
                    "Required public method is missing: " + type.getSimpleName() + "." + methodName,
                    error
            );
        }
    }

    private Constructor<?> requireAccountConstructor(Class<?> accountClass) {
        try {
            return accountClass.getConstructor(
                    String.class, String.class, String.class,
                    String.class, String.class, String.class
            );
        } catch (NoSuchMethodException error) {
            throw new AssertionError(
                    "Add a public UserAccount constructor that accepts all six String fields.",
                    error
            );
        }
    }

    private Object createAccount(
            Class<?> accountClass,
            String firstName,
            String middleName,
            String lastName,
            String address,
            String email,
            String password
    ) throws Exception {
        Constructor<?> constructor = requireAccountConstructor(accountClass);
        try {
            return constructor.newInstance(firstName, middleName, lastName, address, email, password);
        } catch (InvocationTargetException error) {
            throw new AssertionError("The UserAccount constructor failed.", error.getCause());
        }
    }

    private String runMain(String input) throws Exception {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();

        try (PrintStream captureStream = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(captureStream);

            Class<?> mainClass = requireClass("Main");
            Method mainMethod = requirePublicMethod(mainClass, "main", String[].class);
            mainMethod.invoke(null, (Object) new String[]{});

            captureStream.flush();
            return captured.toString(StandardCharsets.UTF_8);
        } catch (InvocationTargetException error) {
            throw new AssertionError("Main.main() failed while processing the supplied input.", error.getCause());
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("UserAccount class exists in the required package")
    void testRequiredClassExists() {
        Class<?> accountClass = requireClass("UserAccount");
        assertTrue(Modifier.isPublic(accountClass.getModifiers()), "Declare UserAccount as a public class.");
    }

    @Test
    @DisplayName("All six account fields are private")
    void testFieldsArePrivate() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        String[] fieldNames = {"firstName", "middleName", "lastName", "address", "email", "password"};

        for (String fieldName : fieldNames) {
            Field field;
            try {
                field = accountClass.getDeclaredField(fieldName);
            } catch (NoSuchFieldException error) {
                throw new AssertionError("Add the required field: " + fieldName, error);
            }
            assertTrue(Modifier.isPrivate(field.getModifiers()), "Make the " + fieldName + " field private.");
        }
    }

    @Test
    @DisplayName("Getter and setter methods work for all six fields")
    void testGettersAndSetters() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        Object account = createAccount(accountClass, "Ana", "Maria", "Reyes", "Quezon City", "ana@school.edu", "SafePass123");

        String[][] properties = {
                {"firstName", "Lia"},
                {"middleName", "Mae"},
                {"lastName", "Santos"},
                {"address", "Manila"},
                {"email", "lia@example.com"},
                {"password", "NewPassword123"}
        };

        for (String[] property : properties) {
            String fieldName = property[0];
            String value = property[1];
            String suffix = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
            Method setter = requirePublicMethod(accountClass, "set" + suffix, String.class);
            Method getter = requirePublicMethod(accountClass, "get" + suffix);

            setter.invoke(account, value);
            assertEquals(value, getter.invoke(account), "Check the getter and setter for " + fieldName + ".");
        }
    }

    @Test
    @DisplayName("Parameterized constructor stores valid values")
    void testParameterizedConstructor() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        Object account = createAccount(accountClass, "Juan", "Santos", "Dela Cruz", "Malabon City", "juan@email.com", "Secret123");

        assertEquals("Juan", requirePublicMethod(accountClass, "getFirstName").invoke(account));
        assertEquals("Santos", requirePublicMethod(accountClass, "getMiddleName").invoke(account));
        assertEquals("Dela Cruz", requirePublicMethod(accountClass, "getLastName").invoke(account));
        assertEquals("Malabon City", requirePublicMethod(accountClass, "getAddress").invoke(account));
        assertEquals("juan@email.com", requirePublicMethod(accountClass, "getEmail").invoke(account));
        assertEquals("Secret123", requirePublicMethod(accountClass, "getPassword").invoke(account));
    }

    @Test
    @DisplayName("Email validation accepts values containing @ and rejects values without it")
    void testEmailValidation() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        Object validAccount = createAccount(accountClass, "A", "B", "C", "Address", "a@b", "Password123");
        Object invalidAccount = createAccount(accountClass, "A", "B", "C", "Address", "invalid-email", "Password123");

        assertEquals("a@b", requirePublicMethod(accountClass, "getEmail").invoke(validAccount));
        assertNull(requirePublicMethod(accountClass, "getEmail").invoke(invalidAccount),
                "An email without @ should remain unset (null).");
    }

    @Test
    @DisplayName("Password validation accepts lengths above eight and rejects shorter values")
    void testPasswordValidation() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        Object validAccount = createAccount(accountClass, "A", "B", "C", "Address", "a@b", "123456789");
        Object invalidAccount = createAccount(accountClass, "A", "B", "C", "Address", "a@b", "12345678");

        assertEquals("123456789", requirePublicMethod(accountClass, "getPassword").invoke(validAccount));
        assertNull(requirePublicMethod(accountClass, "getPassword").invoke(invalidAccount),
                "A password of eight characters or fewer should remain unset (null).");
    }

    @Test
    @DisplayName("toString displays name, email, and address without the password")
    void testToStringContentsAndPasswordPrivacy() throws Exception {
        Class<?> accountClass = requireClass("UserAccount");
        Object account = createAccount(
                accountClass, "Juan", "Santos", "Dela Cruz", "Malabon City",
                "juan@email.com", "DoNotPrint_Secret123"
        );

        Method toStringMethod;
        try {
            toStringMethod = accountClass.getDeclaredMethod("toString");
        } catch (NoSuchMethodException error) {
            throw new AssertionError("Override toString() in UserAccount.", error);
        }

        String output = String.valueOf(toStringMethod.invoke(account));
        assertTrue(output.contains("Juan Santos Dela Cruz"), "toString() should display the full name.");
        assertTrue(output.contains("juan@email.com"), "toString() should display the email.");
        assertTrue(output.contains("Malabon City"), "toString() should display the address.");
        assertFalse(output.contains("DoNotPrint_Secret123"), "Never include the password in toString().");
    }

    @Test
    @DisplayName("Main reads the account fields, displays the account, and hides the password")
    void testMainWithValidInput() throws Exception {
        String output = runMain("Juan\nSantos\nDela Cruz\nMalabon City\njuan@email.com\nSecret123\n");

        assertTrue(output.contains("Juan Santos Dela Cruz"), "Display the user's full name.");
        assertTrue(output.contains("juan@email.com"), "Display the user's email.");
        assertTrue(output.contains("Malabon City"), "Display the user's address.");
        assertFalse(output.contains("Secret123"), "Do not display the password.");
    }

    @Test
    @DisplayName("Main applies email and password validation through the constructor")
    void testMainWithInvalidInput() throws Exception {
        String output = runMain("Juan\nSantos\nDela Cruz\nMalabon City\nabc\nshort\n");

        assertTrue(output.contains("Invalid email format."), "Display the email validation message.");
        assertTrue(output.contains("Password must be longer than 8 characters."), "Display the password validation message.");
        assertTrue(output.contains("Email: null"), "An invalid email should remain unset.");
        assertFalse(output.contains("short"), "Do not display the password, even when it is invalid.");
    }
}
