package io.github.sashirestela.javatoon;

/**
 * Exception thrown for TOON format violations.
 * Used for all strict-mode errors and encoding violations.
 */
public class ToonException extends Exception {
    private final int lineNumber;
    private final int column;
    
    public ToonException(String message, int lineNumber, int column) {
        super(String.format("Line %d, Column %d: %s", lineNumber, column, message));
        this.lineNumber = lineNumber;
        this.column = column;
    }
    
    public ToonException(String message) {
        super(message);
        this.lineNumber = -1;
        this.column = -1;
    }
    
    public int getLineNumber() {
        return lineNumber;
    }
    
    public int getColumn() {
        return column;
    }
}
