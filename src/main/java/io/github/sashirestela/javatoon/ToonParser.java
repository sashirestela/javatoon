package io.github.sashirestela.javatoon;

import java.util.*;

/**
 * Parser for TOON format - Complete Working Version
 * Handles both primitive arrays (inline) and tabular arrays (row-based)
 */
class ToonParser {
    private final List<ToonToken> tokens;
    private final ToonOptions options;
    private int pos = 0;
    private int currentLine = 1;

    ToonParser(List<ToonToken> tokens, ToonOptions options) {
        this.tokens = tokens;
        this.options = options;
    }

    Object parse() throws ToonException {
        skipBlankLines();
        if (pos >= tokens.size() - 1) {
            return new LinkedHashMap<String, Object>();
        }

        // Check if root is array
        ToonToken first = peek();
        if (first.type == TokenType.BRACKET_OPEN) {
            return parseRootArray();
        }

        // Parse as object
        return parseObject(0);
    }

    /**
     * Overload for standard object parsing.
     */
    private Map<String, Object> parseObject(int depth) throws ToonException {
        return parseObject(depth, false);
    }

    /**
     * Parses an object.
     * 
     * @param depth        The expected indentation depth for keys in this object.
     * @param fromExpanded If true, the first key is expected to be *deeper* than
     *                     depth,
     *                     and that new depth becomes the base for this object.
     */
    private Map<String, Object> parseObject(int depth, boolean fromExpanded) throws ToonException {
        Map<String, Object> result = new LinkedHashMap<>();
        boolean isFirst = fromExpanded;

        while (hasMore()) {
            skipBlankLines();
            if (!hasMore())
                break;

            ToonToken token = peek();
            if (token.type == TokenType.EOF)
                break;

            int tokenDepth = getTokenDepth(token);

            if (isFirst) {
                // If we're parsing an object from an expanded list item (e.g., "- a: 1"),
                // the first key *must* be indented relative to the hyphen's depth.
                // This first key's depth sets the new "base depth" for this object.
                if (tokenDepth <= depth) {
                    if (hasMore() && peek().type != TokenType.EOF) {
                        throw new ToonException("Expected indented object key after hyphen", token.line, token.column);
                    } else {
                        break; // e.g., " - " followed by EOF or end of array
                    }
                }
                depth = tokenDepth; // The first key's depth becomes the new base depth
                isFirst = false;
            }

            if (tokenDepth < depth)
                return result; // We've indented out, end of this object
            if (tokenDepth > depth) {
                throw new ToonException("Unexpected indentation", token.line, token.column);
            }

            String key = parseKey();

            // Check if next is '[' (array header)
            if (peek().type == TokenType.BRACKET_OPEN) {
                Object array = parseArrayHeader(key, depth);
                result.put(key, array);
            } else {
                // Regular field
                expect(TokenType.COLON, "Expected ':' after key");
                Object value = parseFieldValue(depth);
                result.put(key, value);
            }
        }

        return result;
    }

    private Object parseFieldValue(int depth) throws ToonException {
        ToonToken next = peek();

        // If the value is on the next line (i.e., a nested object)
        if (next.type == TokenType.INDENT || next.type == TokenType.EOF) {
            if (next.type == TokenType.INDENT) {
                next(); // consume newline
            }
            // Check for empty object
            if (!hasMore() || getTokenDepth(peek()) <= depth) {
                return new LinkedHashMap<String, Object>();
            }
            return parseObject(depth + 1); // Calls parseObject(depth + 1, false)
        } else {
            // If the value is on the same line (i.e., a primitive)
            Object value = parsePrimitiveValue(next());
            // Must be followed by a newline or EOF
            if (peek().type != TokenType.INDENT && peek().type != TokenType.EOF) {
                throw new ToonException("Expected newline after primitive value", peek().line, peek().column);
            }
            if (peek().type == TokenType.INDENT) {
                next(); // consume newline
            }
            return value;
        }
    }

    private Object parseArrayHeader(String key, int depth) throws ToonException {
        next(); // consume '['

        ToonToken lengthToken = next();
        if (lengthToken.type != TokenType.NUMBER) {
            throw new ToonException("Expected array length number", lengthToken.line, lengthToken.column);
        }
        int length = Integer.parseInt(lengthToken.value);

        // Check for delimiter symbol
        ToonOptions.Delimiter activeDelimiter = ToonOptions.Delimiter.COMMA;
        if (peek().type == TokenType.TAB) {
            activeDelimiter = ToonOptions.Delimiter.TAB;
            next();
        } else if (peek().type == TokenType.PIPE) {
            activeDelimiter = ToonOptions.Delimiter.PIPE;
            next();
        }

        expect(TokenType.BRACKET_CLOSE, "Expected ']'");

        // Check for field list (tabular array)
        List<String> fieldNames = null;
        if (peek().type == TokenType.BRACE_OPEN) {
            next(); // consume '{'
            fieldNames = parseFieldList(activeDelimiter);
            expect(TokenType.BRACE_CLOSE, "Expected '}'");
        }

        expect(TokenType.COLON, "Expected ':' after array header");

        // Consume newline (if value is on next line)
        boolean valueOnNextLine = false;
        if (peek().type == TokenType.INDENT) {
            next();
            valueOnNextLine = true;
        }

        if (fieldNames != null) {
            // Tabular array (must be on next lines)
            if (!valueOnNextLine && length > 0) {
                throw new ToonException("Tabular array data must start on a new line", currentLine, 1);
            }
            return parseTabularArray(length, fieldNames, activeDelimiter, depth);
        } else if (valueOnNextLine && peek().type == TokenType.HYPHEN) {
            // Expanded/Mixed array (must start with hyphen)
            return parseMixedArray(length, activeDelimiter, depth);
        } else if (!valueOnNextLine) {
            // Primitive array (must be inline)
            return parseInlineArray(length, activeDelimiter);
        } else {
            // Empty expanded array [0]:\n
            if (length == 0)
                return new ArrayList<>();
            // Error: e.g., [1]:\n (with no hyphen)
            throw new ToonException("Expected array items to follow", peek().line, peek().column);
        }
    }

    /**
     * Parses tabular array rows - each row is at depth+1
     */
    private List<Map<String, Object>> parseTabularArray(int expectedLength, List<String> fieldNames,
            ToonOptions.Delimiter delimiter, int parentDepth) throws ToonException {
        List<Map<String, Object>> array = new ArrayList<>();
        int rowDepth = parentDepth + 1;

        while (hasMore() && peek().type != TokenType.EOF) {
            skipBlankLines();
            if (!hasMore() || peek().type == TokenType.EOF)
                break;

            ToonToken token = peek();
            int tokenDepth = getTokenDepth(token);

            // Stop if not at correct row depth
            if (tokenDepth < rowDepth) {
                break; // End of array, indented out
            }
            if (tokenDepth > rowDepth) {
                throw new ToonException("Unexpected indentation for table row", token.line, token.column);
            }

            // Parse row values until newline
            List<String> values = parseDelimitedValuesUntilNewline(delimiter);

            // Create row object
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < Math.min(values.size(), fieldNames.size()); i++) {
                row.put(fieldNames.get(i), parsePrimitiveValue(values.get(i)));
            }
            // Fill missing values with null
            for (int i = values.size(); i < fieldNames.size(); i++) {
                row.put(fieldNames.get(i), null);
            }
            array.add(row);

            // Consume newline if present
            if (peek().type == TokenType.INDENT) {
                next();
            }
        }

        // Validate row count
        if (options.strictMode() && array.size() != expectedLength) {
            throw new ToonException("Array length mismatch: expected " + expectedLength + " rows, got " + array.size(),
                    currentLine, 1);
        }

        return array;
    }

    /**
     * Parses inline primitive array values (same line as header)
     */
    private List<Object> parseInlineArray(int expectedLength, ToonOptions.Delimiter delimiter) throws ToonException {
        List<Object> array = new ArrayList<>();

        // Handle empty array [0]: \n
        if (expectedLength == 0) {
            if (peek().type == TokenType.INDENT) {
                next(); // consume newline
            }
            return array;
        }

        // Parse values until newline or EOF
        while (hasMore() && peek().type != TokenType.INDENT && peek().type != TokenType.EOF) {
            Object value = parsePrimitiveValue(next());
            array.add(value);

            // Check for delimiter
            ToonToken token = peek();
            if ((delimiter == ToonOptions.Delimiter.COMMA && token.type == TokenType.COMMA) ||
                    (delimiter == ToonOptions.Delimiter.TAB && token.type == TokenType.TAB) ||
                    (delimiter == ToonOptions.Delimiter.PIPE && token.type == TokenType.PIPE)) {
                next(); // consume delimiter
            } else {
                // If no delimiter, we must be at the end of the line
                break;
            }
        }

        // Validate array length
        if (options.strictMode() && array.size() != expectedLength) {
            throw new ToonException("Array length mismatch: expected " + expectedLength + ", got " + array.size(),
                    currentLine, 1);
        }

        // Consume newline
        if (peek().type == TokenType.INDENT) {
            next();
        }

        return array;
    }

    /**
     * **FIXED METHOD**
     * Parses expanded array items (e.g., - item1\n - item2\n)
     */
    private List<Object> parseMixedArray(int expectedLength, ToonOptions.Delimiter delimiter, int parentDepth)
            throws ToonException {
        List<Object> array = new ArrayList<>();
        int itemDepth = parentDepth + 1;

        while (hasMore()) {
            skipBlankLines();
            if (!hasMore() || peek().type == TokenType.EOF)
                break;

            ToonToken token = peek();

            // Check indentation level
            int tokenDepth = getTokenDepth(token);
            if (tokenDepth < itemDepth) {
                break; // End of array, indented back out
            }

            // We must be at the correct depth (itemDepth).
            // Check for the hyphen.
            if (token.type != TokenType.HYPHEN) {
                // Not a hyphen, so it's not a list item at this depth.
                // End of the array.
                break;
            }

            // Consume the HYPHEN token
            next();

            // Now, check what follows the hyphen
            ToonToken nextToken = peek();

            if (nextToken.type == TokenType.INDENT) {
                // Case: - \n (Object starts on next line)
                next(); // consume newline
                Object value = parseObject(itemDepth + 1); // Calls parseObject(depth, false)
                array.add(value);
            } else if (nextToken.type == TokenType.KEY) {
                // Case: - key... (Could be object or primitive string)

                // Peek one more token ahead
                ToonToken afterKey = (pos + 1 < tokens.size()) ? tokens.get(pos + 1) : tokens.get(tokens.size() - 1); // Get
                                                                                                                      // EOF
                                                                                                                      // if
                                                                                                                      // at
                                                                                                                      // end

                if (afterKey.type == TokenType.COLON) {
                    // Case: - key: value (Object starts on this line)
                    Object value = parseObject(itemDepth, true); // Calls parseObject(depth, true)
                    array.add(value);
                } else if (afterKey.type == TokenType.BRACKET_OPEN) {
                    next();
                    Object inlineArray = parseArrayHeader(nextToken.value, tokenDepth);
                    array.add(inlineArray);
                } else  {
                    // Case: - text (Primitive unquoted string)
                    handlePrimitiveArrayItem(array);
                }
            } else if (nextToken.type == TokenType.STRING ||
                    nextToken.type == TokenType.NUMBER ||
                    nextToken.type == TokenType.BOOLEAN ||
                    nextToken.type == TokenType.NULL) {
                // Case: - 1 (Primitive)
                handlePrimitiveArrayItem(array);
            } else {
                throw new ToonException("Unexpected token after array item hyphen: " + nextToken.type,
                        nextToken.line, nextToken.column);
            }
        }

        // Validate row count
        if (options.strictMode() && array.size() != expectedLength) {
            throw new ToonException("Array length mismatch: expected " + expectedLength + " rows, got " + array.size(),
                    currentLine, 1);
        }

        return array;
    }

    /**
     * Helper method to parse a primitive item in an expanded array
     * (e.g., "- 1" or "- text")
     */
    private void handlePrimitiveArrayItem(List<Object> array) throws ToonException {
        Object value = parsePrimitiveValue(next()); // Consumes KEY, STRING, NUMBER, etc.
        array.add(value);

        if (peek().type != TokenType.INDENT && peek().type != TokenType.EOF) {
            throw new ToonException("Expected newline after primitive array item", peek().line, peek().column);
        }
        if (peek().type == TokenType.INDENT) {
            next(); // consume newline
        }
    }

    /**
     * Parses values until newline token
     */
    private List<String> parseDelimitedValuesUntilNewline(ToonOptions.Delimiter delimiter) throws ToonException {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        while (hasMore()) {
            ToonToken token = peek();

            // Stop at newline or EOF
            if (token.type == TokenType.INDENT || token.type == TokenType.EOF) {
                values.add(current.toString().trim());
                break;
            }

            token = next();

            if (token.type == TokenType.STRING) {
                // Re-quote strings so parsePrimitiveValue works correctly
                current.append('"').append(token.value).append('"');
            } else if (token.type == TokenType.KEY || token.type == TokenType.NUMBER ||
                    token.type == TokenType.BOOLEAN || token.type == TokenType.NULL) {
                current.append(token.value);
            } else if ((delimiter == ToonOptions.Delimiter.COMMA && token.type == TokenType.COMMA) ||
                    (delimiter == ToonOptions.Delimiter.TAB && token.type == TokenType.TAB) ||
                    (delimiter == ToonOptions.Delimiter.PIPE && token.type == TokenType.PIPE)) {
                values.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                // Append other characters (like spaces)
                current.append(token.value);
            }
        }

        return values;
    }

    private Object parseRootArray() throws ToonException {
        // A root array is just an array header at depth -1
        return parseArrayHeader("", -1);
    }

    /**
     * Gets indentation depth from token's column position
     * * @throws ToonException
     */
    private int getTokenDepth(ToonToken token) throws ToonException {
        int leadingSpaces = token.column - 1;
        // Allow any indentation for root (depth 0)
        if (leadingSpaces == 0)
            return 0;

        if (options.strictMode() && leadingSpaces % options.indentSize() != 0) {
            throw new ToonException("Indentation must be a multiple of " + options.indentSize(), token.line,
                    token.column);
        }
        return leadingSpaces / options.indentSize();
    }

    private void skipBlankLines() {
        while (hasMore() && peek().type == TokenType.INDENT) {
            next();
        }
    }

    // Helper methods
    private String parseKey() throws ToonException {
        ToonToken token = next();
        if (token.type == TokenType.STRING)
            return token.value;
        if (token.type == TokenType.KEY)
            return token.value;
        throw new ToonException("Expected key, got: " + token.type, token.line, token.column);
    }

    private Object parsePrimitiveValue(ToonToken token) throws ToonException {
        return parsePrimitiveValue(token.value);
    }

    private Object parsePrimitiveValue(String tokenStr) throws ToonException {
        if (tokenStr.equals("true"))
            return true;
        if (tokenStr.equals("false"))
            return false;
        if (tokenStr.equals("null"))
            return null;

        // Handle quoted string
        if (tokenStr.startsWith("\"") && tokenStr.endsWith("\"")) {
            return tokenStr.substring(1, tokenStr.length() - 1);
        }

        try {
            // Try parsing as a number
            double d = Double.parseDouble(tokenStr);
            if (!tokenStr.contains("e") && !tokenStr.contains("E") && d == (long) d)
                return (long) d;
            return d;
        } catch (NumberFormatException e) {
            // Not a number, return as unquoted string
            return tokenStr;
        }
    }

    private List<String> parseFieldList(ToonOptions.Delimiter delimiter) throws ToonException {
        List<String> fields = new ArrayList<>();
        while (hasMore()) {
            ToonToken token = peek();
            if (token.type == TokenType.BRACE_CLOSE || token.type == TokenType.EOF)
                break;

            // Consume delimiter if present
            if ((delimiter == ToonOptions.Delimiter.COMMA && token.type == TokenType.COMMA) ||
                    (delimiter == ToonOptions.Delimiter.TAB && token.type == TokenType.TAB) ||
                    (delimiter == ToonOptions.Delimiter.PIPE && token.type == TokenType.PIPE)) {
                next();
                token = peek();
                if (token.type == TokenType.BRACE_CLOSE)
                    break; // trailing delimiter
            }

            token = next();
            if (token.type == TokenType.STRING || token.type == TokenType.KEY) {
                fields.add(token.value);
            }
        }
        return fields;
    }

    private void expect(TokenType type, String message) throws ToonException {
        ToonToken token = next();
        if (token.type != type) {
            throw new ToonException(message + ". Got " + token.type + " instead.", token.line, token.column);
        }
    }

    private ToonToken peek() {
        return pos < tokens.size() ? tokens.get(pos) : tokens.get(tokens.size() - 1);
    }

    private ToonToken next() {
        if (pos < tokens.size()) {
            ToonToken token = tokens.get(pos++);
            currentLine = token.line;
            return token;
        }
        return tokens.get(tokens.size() - 1);
    }

    private boolean hasMore() {
        return pos < tokens.size() - 1; // -1 to exclude EOF
    }
}
