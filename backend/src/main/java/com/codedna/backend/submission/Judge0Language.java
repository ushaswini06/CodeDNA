package com.codedna.backend.submission;

import java.util.Locale;

/**
 * Maps CodeDNA canonical language keys to Judge0 CE language IDs.
 */
public enum Judge0Language {
    JAVA("java", 62),
    PYTHON("python", 71),
    C("c", 50),
    CPP("cpp", 54),
    JAVASCRIPT("javascript", 63);

    private final String key;
    private final int judge0Id;

    Judge0Language(String key, int judge0Id) {
        this.key = key;
        this.judge0Id = judge0Id;
    }

    public String getKey() {
        return key;
    }

    public int getJudge0Id() {
        return judge0Id;
    }

    public static Judge0Language fromKey(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Language is required.");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "java" -> JAVA;
            case "python", "python3", "py" -> PYTHON;
            case "c" -> C;
            case "cpp", "c++" -> CPP;
            case "javascript", "js", "node" -> JAVASCRIPT;
            default -> throw new IllegalArgumentException(
                    "Unsupported language: " + raw + ". Supported: java, python, c, cpp, javascript.");
        };
    }
}

