package com.joysistvi.s10.activity;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class ConsoleTestBase {
    protected final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private static final InputStream ORIGINAL_IN = System.in;
    private static final PrintStream ORIGINAL_OUT = System.out;

    @BeforeEach
    public void setUpStreams() {
        outContent.reset();
        System.setIn(ORIGINAL_IN);
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    public void restoreStreams() {
        System.setIn(ORIGINAL_IN);
        System.setOut(ORIGINAL_OUT);
    }

    protected void provideInput(String data) {
        System.setIn(new ByteArrayInputStream(data.getBytes(StandardCharsets.UTF_8)));
    }

    protected String getOutput() {
        return outContent.toString(StandardCharsets.UTF_8);
    }
}
