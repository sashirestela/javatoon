package io.github.sashirestela.javatoon;

import java.util.ArrayList;
import java.util.List;

/**
 * Tokenizer for TOON format.
 * Implements lexical analysis per Sections 6-7 of the specification.
 */
class ToonTokenizer {
    private final String input;
    private final ToonOptions.Delimiter documentDelimiter;
    private final boolean strictMode;
    private int pos = 0;
    private int line = 1;
    private int column = 1;
    private final int indentSize;

    ToonTokenizer(String input, ToonOptions options) {
        this.input = input;
        this.documentDelimiter = options.documentDelimiter();
        this.strictMode = options.strictMode();
        this.indentSize = options.indentSize();
    }

    List<ToonToken> tokenize() throws ToonException {
        List<ToonToken> tokens = new ArrayList<>();

        while (pos < input.length()) {
            skipWhitespace();
            if (pos >= input.length())
                break;

            char ch = input.charAt(pos);
            int startLine = line;
            int startCol = column;

            // Handle newlines
            if (ch == '\n') {
                tokens.add(new ToonToken(TokenType.INDENT, "", startLine, startCol));
                consume();
                continue;
            }

            // Handle structural characters
            if (ch == ':') {
                tokens.add(new ToonToken(TokenType.COLON, ":", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '[') {
                tokens.add(new ToonToken(TokenType.BRACKET_OPEN, "[", startLine, startCol));
                consume();
                continue;
            }
            if (ch == ']') {
                tokens.add(new ToonToken(TokenType.BRACKET_CLOSE, "]", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '{') {
                tokens.add(new ToonToken(TokenType.BRACE_OPEN, "{", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '}') {
                tokens.add(new ToonToken(TokenType.BRACE_CLOSE, "}", startLine, startCol));
                consume();
                continue;
            }
            if (ch == ',') {
                tokens.add(new ToonToken(TokenType.COMMA, ",", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '|') {
                tokens.add(new ToonToken(TokenType.PIPE, "|", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '\t') {
                tokens.add(new ToonToken(TokenType.TAB, "\t", startLine, startCol));
                consume();
                continue;
            }
            if (ch == '-') {
                // Check if this is a list item marker (followed by space)
                if (pos + 1 < input.length() && input.charAt(pos + 1) == ' ') {
                    tokens.add(new ToonToken(TokenType.HYPHEN, "-", startLine, startCol));
                    consume();
                    consume(); // consume "- "
                    skipWhitespace();
                    continue;
                }
            }

            // Handle quoted strings
            if (ch == '"') {
                tokens.add(readString());
                continue;
            }

            // Handle unquoted tokens (keys, numbers, booleans, null)
            tokens.add(readUnquotedToken(startLine, startCol));
        }

        tokens.add(new ToonToken(TokenType.EOF, "", line, column));
        return tokens;
    }

    private ToonToken readString() throws ToonException {
        int startLine = line;
        int startCol = column;
        consume(); // consume opening quote

        StringBuilder sb = new StringBuilder();
        while (pos < input.length() && input.charAt(pos) != '"') {
            char ch = input.charAt(pos);
            if (ch == '\\') {
                consume();
                if (pos >= input.length()) {
                    throw new ToonException("Unterminated escape sequence", line, column);
                }
                char escaped = input.charAt(pos);
                switch (escaped) {
                    case '\\':
                        sb.append('\\');
                        break;
                    case '"':
                        sb.append('"');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    default:
                        if (strictMode) {
                            throw new ToonException("Invalid escape sequence: \\" + escaped, line, column);
                        }
                        sb.append(escaped);
                }
            } else {
                sb.append(ch);
            }
            consume();
        }

        if (pos >= input.length() || input.charAt(pos) != '"') {
            throw new ToonException("Unterminated string", startLine, startCol);
        }
        consume(); // consume closing quote

        return new ToonToken(getTokenType(), sb.toString(), startLine, startCol);
    }

    private ToonToken readUnquotedToken(int startLine, int startCol) throws ToonException {
        StringBuilder sb = new StringBuilder();

        while (pos < input.length()) {
            char ch = input.charAt(pos);
            // Stop at structural characters including '['
            if (ch == ':' || ch == '[' || ch == ']' || ch == '{' || ch == '}' || ch == ',' || ch == '|' || ch == '\t'
                    || ch == '\n' || ch == '"') {
                break;
            }
            sb.append(ch);
            consume();
        }

        String value = sb.toString().trim();
        if (value.isEmpty()) {
            throw new ToonException("Unexpected character: " + input.charAt(pos), line, column);
        }

        // Determine token type
        if (value.equals("true") || value.equals("false")) {
            return new ToonToken(TokenType.BOOLEAN, value, startLine, startCol);
        }
        if (value.equals("null")) {
            return new ToonToken(TokenType.NULL, value, startLine, startCol);
        }
        if (isNumeric(value)) {
            return new ToonToken(TokenType.NUMBER, value, startLine, startCol);
        }

        return new ToonToken(getTokenType(), value, startLine, startCol);
    }

    private TokenType getTokenType() {
        TokenType tokenType = TokenType.STRING;
        if (pos < input.length()) {
            char ch = input.charAt(pos);
            if (ch == ':' || ch == '[') {
                tokenType = TokenType.KEY;
            }
        }
        return tokenType;
    }

    private boolean isNumeric(String s) {
        if (s.isEmpty())
            return false;
        try {
            // Check for leading zeros (forbidden in strict mode for unquoted)
            if (s.length() > 1 && s.charAt(0) == '0' && Character.isDigit(s.charAt(1))) {
                return false; // Treat as string
            }
            // Accept both decimal and exponent forms
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void skipWhitespace() {
        while (pos < input.length() && input.charAt(pos) == ' ') {
            consume();
        }
    }

    private void consume() {
        if (pos < input.length()) {
            if (input.charAt(pos) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
            pos++;
        }
    }
}
