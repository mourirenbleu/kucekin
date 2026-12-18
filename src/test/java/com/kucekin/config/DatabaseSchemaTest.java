package com.kucekin.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSchemaTest {
    @Test void canonicalSchemaContainsSequenceTableAndBackfill() throws Exception {
        String schema = Files.readString(Path.of("database", "kucekin.sql"));
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS order_code_sequences"));
        assertTrue(schema.contains("INSERT INTO order_code_sequences"));
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS orders"));
    }

    @Test void splitterSkipsDatabaseSelectionAndKeepsSemicolonsInStrings() {
        List<String> statements = DatabaseInitializer.splitStatements("""
                -- comment; ignored
                CREATE DATABASE IF NOT EXISTS kucekin;
                USE kucekin;
                CREATE TABLE example (note VARCHAR(20) DEFAULT 'a;b');
                INSERT INTO example(note) VALUES('x;y');
                """);
        assertEquals(2, statements.size());
        assertTrue(statements.get(0).contains("'a;b'"));
        assertTrue(statements.get(1).contains("'x;y'"));
    }
}
