package io.github.sashirestela.javatoon;

/**
 * Token types used during TOON parsing.
 */
enum TokenType {
    KEY,
    COLON,
    BRACKET_OPEN,
    BRACKET_CLOSE,
    BRACE_OPEN,
    BRACE_CLOSE,
    COMMA,
    PIPE,
    TAB,
    STRING,
    NUMBER,
    BOOLEAN,
    NULL,
    HYPHEN,
    EOF,
    INDENT
}

/**
 * Token representing a parsed element in TOON format.
 */
class ToonToken {
    final TokenType type;
    final String value;
    final int line;
    final int column;
    
    ToonToken(TokenType type, String value, int line, int column) {
        this.type = type;
        this.value = value;
        this.line = line;
        this.column = column;
    }
    
    @Override
    public String toString() {
        return String.format("Token[%s:%s at %d:%d]", type, value, line, column);
    }
}
