package io.github.sashirestela.javatoon;

/**
 * Configuration options for TOON encoding and decoding.
 * Implements options from Section 13 of the TOON specification.
 */
public class ToonOptions {
    private final int indentSize;
    private final Delimiter documentDelimiter;
    private final boolean strictMode;
    private final KeyFoldingMode keyFoldingMode;
    private final int flattenDepth;
    private final PathExpansionMode expandPathsMode;

    public enum Delimiter {
        COMMA(",", ""),
        TAB("\t", "\t"),
        PIPE("|", "|");

        private final String value;
        private final String headerValue;

        Delimiter(String value, String headerValue) {
            this.value = value;
            this.headerValue = headerValue;
        }

        public String getValue() {
            return value;
        }

        public String getHeaderValue() {
            return headerValue;
        }
    }

    public enum KeyFoldingMode {
        OFF, SAFE
    }

    public enum PathExpansionMode {
        OFF, SAFE
    }

    public static class Builder {
        private int indentSize = 2;
        private Delimiter documentDelimiter = Delimiter.COMMA;
        private boolean strictMode = true;
        private KeyFoldingMode keyFoldingMode = KeyFoldingMode.OFF;
        private int flattenDepth = Integer.MAX_VALUE;
        private PathExpansionMode expandPathsMode = PathExpansionMode.OFF;

        public Builder indentSize(int indentSize) {
            if (indentSize <= 0) {
                throw new IllegalArgumentException("indentSize must be positive");
            }
            this.indentSize = indentSize;
            return this;
        }

        public Builder documentDelimiter(Delimiter delimiter) {
            this.documentDelimiter = delimiter;
            return this;
        }

        public Builder strictMode(boolean strictMode) {
            this.strictMode = strictMode;
            return this;
        }

        public Builder keyFoldingMode(KeyFoldingMode mode) {
            this.keyFoldingMode = mode;
            return this;
        }

        public Builder flattenDepth(int depth) {
            if (depth < 0) {
                throw new IllegalArgumentException("flattenDepth must be non-negative");
            }
            this.flattenDepth = depth;
            return this;
        }

        public Builder expandPathsMode(PathExpansionMode mode) {
            this.expandPathsMode = mode;
            return this;
        }

        public ToonOptions build() {
            return new ToonOptions(this);
        }
    }

    private ToonOptions(Builder builder) {
        this.indentSize = builder.indentSize;
        this.documentDelimiter = builder.documentDelimiter;
        this.strictMode = builder.strictMode;
        this.keyFoldingMode = builder.keyFoldingMode;
        this.flattenDepth = builder.flattenDepth;
        this.expandPathsMode = builder.expandPathsMode;
    }

    // Getters
    public int indentSize() {
        return indentSize;
    }

    public Delimiter documentDelimiter() {
        return documentDelimiter;
    }

    public boolean strictMode() {
        return strictMode;
    }

    public KeyFoldingMode keyFoldingMode() {
        return keyFoldingMode;
    }

    public int flattenDepth() {
        return flattenDepth;
    }

    public PathExpansionMode expandPathsMode() {
        return expandPathsMode;
    }

    // Default instance
    public static final ToonOptions DEFAULT = new Builder().build();
}
