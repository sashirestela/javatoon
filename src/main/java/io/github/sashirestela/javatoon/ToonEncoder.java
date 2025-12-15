package io.github.sashirestela.javatoon;

import java.io.StringWriter;
import java.io.Writer;
import java.util.*;

public class ToonEncoder implements AutoCloseable {
    private final ToonOptions options;
    private final Writer writer;
    private final String indentStr;

    public ToonEncoder(Writer writer) {
        this(writer, ToonOptions.DEFAULT);
    }

    public ToonEncoder(Writer writer, ToonOptions options) {
        this.writer = writer;
        this.options = options;
        this.indentStr = " ".repeat(options.indentSize());
    }

    public static String encode(Object value) throws ToonException {
        return encode(value, ToonOptions.DEFAULT);
    }

    public static String encode(Object value, ToonOptions options) throws ToonException {
        StringWriter sw = new StringWriter();
        try (ToonEncoder encoder = new ToonEncoder(sw, options)) {
            encoder.writeValue(value);
            return sw.toString();
        } catch (Exception e) {
            throw new ToonException("Encoding failed: " + e.getMessage());
        }
    }

    public void writeValue(Object value) throws ToonException {
        if (value instanceof Map) {
            writeObjectContent((Map<String, Object>) value, 0);
        } else if (value instanceof List) {
            writeRootArray((List<Object>) value);
        } else {
            writePrimitiveValue(value);
            write("\n");
        }
    }

    private void writeObjectContent(Map<String, Object> obj, int depth) throws ToonException {
        writeObjectContent(obj, depth, false);
    }

    @SuppressWarnings("unchecked")
    private void writeObjectContent(Map<String, Object> obj, int depth, boolean fromExpanded) throws ToonException {
        boolean first = true;
        for (Map.Entry<String, Object> entry : obj.entrySet()) {
            if (!first || !fromExpanded) {
                writeIndent(depth);
            }

            String key = entry.getKey();
            Object value = entry.getValue();

            // Check for Key Folding
            if (options.keyFoldingMode() == ToonOptions.KeyFoldingMode.SAFE &&
                    value instanceof Map &&
                    ((Map<?, ?>) value).size() == 1) {

                // Drill down to find the leaf
                StringBuilder compositeKey = new StringBuilder(key);
                Object currentVal = value;
                boolean folded = false;

                while (currentVal instanceof Map && ((Map<?, ?>) currentVal).size() == 1) {
                    Map<String, Object> innerMap = (Map<String, Object>) currentVal;
                    String innerKey = innerMap.keySet().iterator().next();

                    // Basic check for key validity for dot notation
                    if (innerKey.matches("^[A-Za-z0-9_]+$")) {
                        compositeKey.append(".").append(innerKey);
                        currentVal = innerMap.get(innerKey);
                        folded = true;
                    } else {
                        break;
                    }
                }

                if (folded) {
                    // We found a fold, handle write
                    value = currentVal;
                    key = compositeKey.toString();
                    // Continue with standard write logic using new Key and Value
                }
            }

            if (value instanceof List) {
                // For arrays, write key then array header (no colon separation)
                writeArrayWithKey((List<Object>) value, key, depth);
            } else if (value instanceof Map) {
                // For objects, write key: then recurse
                writeKey(key);
                write(":\n");
                writeObjectContent((Map<String, Object>) value, depth + 1);
            } else {
                // For primitives, write key: value
                writeKey(key);
                write(": ");
                writePrimitiveValue(value);
                write("\n");
            }
            first = false;
        }
    }

    /**
     * Writes array immediately after key with NO colon between them
     * Format: key[N]: values
     */
    private void writeArrayWithKey(List<Object> array, String key, int parentDepth) throws ToonException {
        if (array.isEmpty()) {
            writeArrayHeader(key, 0, ":\n");
        } else if (isPrimitiveArray(array)) {
            writeArrayHeader(key, array.size(), ": ");
            for (int i = 0; i < array.size(); i++) {
                if (i > 0)
                    writeDelimiter();
                writePrimitiveValue(array.get(i));
            }
            write("\n");
        } else if (isTabularArray(array)) {
            @SuppressWarnings("unchecked")
            Map<String, Object> firstItem = (Map<String, Object>) array.get(0);
            List<String> fieldNames = new ArrayList<>(firstItem.keySet());
            writeArrayHeader(key, array.size(), "{");
            for (int i = 0; i < fieldNames.size(); i++) {
                if (i > 0)
                    writeDelimiter();
                writeKey(fieldNames.get(i));
            }
            write("}:\n");

            writeRows(array, parentDepth + 1, fieldNames);
        } else {
            writeArrayHeader(key, array.size(), ":\n");
            writeExpandedArrayContent(array, parentDepth + 1);
        }
    }

    private void writeRootArray(List<Object> array) throws ToonException {
        if (array.isEmpty()) {
            writeArrayHeader("", 0, "\n");
        } else if (isPrimitiveArray(array)) {
            writeArrayHeader("", array.size(), ": ");
            for (int i = 0; i < array.size(); i++) {
                if (i > 0)
                    writeDelimiter();
                writePrimitiveValue(array.get(i));
            }
            write("\n");
        } else if (isTabularArray(array)) {
            @SuppressWarnings("unchecked")
            Map<String, Object> firstItem = (Map<String, Object>) array.get(0);
            List<String> fieldNames = new ArrayList<>(firstItem.keySet());
            writeArrayHeader("", array.size(), "{");
            for (int i = 0; i < fieldNames.size(); i++) {
                if (i > 0)
                    writeDelimiter();
                writeKey(fieldNames.get(i));
            }
            write("}:\n");

            writeRows(array, 1, fieldNames);
        } else {
            writeArrayHeader("", array.size(), ":\n");
            writeExpandedArrayContent(array, 1);
        }
    }

    private void writeRows(List<Object> array, int rowDepth, List<String> fieldNames) throws ToonException {
        for (Object item : array) {
            @SuppressWarnings("unchecked")
            Map<String, Object> obj = (Map<String, Object>) item;
            writeIndent(rowDepth);
            boolean first = true;
            for (String field : fieldNames) {
                if (!first)
                    writeDelimiter();
                Object value = obj.get(field);
                writePrimitiveValue(value);
                first = false;
            }
            write("\n");
        }
    }

    private void writeExpandedArrayContent(List<Object> array, int itemDepth) throws ToonException {
        for (Object item : array) {
            writeIndent(itemDepth);
            if (item instanceof Map) {
                write("- ");
                writeObjectContent((Map<String, Object>) item, itemDepth + 1, true);
            } else {
                write("- ");
                writePrimitiveValue(item);
                write("\n");
            }
        }
    }

    // ... helper methods unchanged ...
    private boolean isPrimitiveArray(List<Object> array) {
        for (Object item : array) {
            if (item instanceof Map || item instanceof List) {
                return false;
            }
        }
        return true;
    }

    private boolean isTabularArray(List<Object> array) {
        if (array.isEmpty() || !(array.get(0) instanceof Map)) {
            return false;
        }
        Set<String> expectedKeys = ((Map<String, Object>) array.get(0)).keySet();
        for (Object item : array) {
            if (!(item instanceof Map))
                return false;
            Map<String, Object> obj = (Map<String, Object>) item;
            if (!obj.keySet().equals(expectedKeys))
                return false;
            for (Object value : obj.values()) {
                if (value instanceof Map || value instanceof List) {
                    return false;
                }
            }
        }
        return true;
    }

    private void writeKey(String key) throws ToonException {
        if (key.matches("^[A-Za-z_][A-Za-z0-9_.]*$")) {
            write(key);
        } else {
            write("\"");
            write(escapeString(key));
            write("\"");
        }
    }

    private void writeArrayHeader(String key, int size, String headEnding) throws ToonException {
        if (!key.isBlank()) {
            write(key);
        }
        write("[" + size + options.documentDelimiter().getHeaderValue() + "]" + headEnding);
    }

    private void writeDelimiter() throws ToonException {
        write(options.documentDelimiter().getValue());
    }

    private void writePrimitiveValue(Object value) throws ToonException {
        if (value == null)
            write("null");
        else if (value instanceof String)
            writeString((String) value);
        else if (value instanceof Number)
            writeNumber((Number) value);
        else if (value instanceof Boolean)
            write(value.toString());
        else
            writeString(value.toString());
    }

    private void writeString(String str) throws ToonException {
        if (needsQuoting(str)) {
            write("\"");
            write(escapeString(str));
            write("\"");
        } else {
            write(str);
        }
    }

    private void writeNumber(Number num) throws ToonException {
        if (Double.isNaN(num.doubleValue()) ||
                num.doubleValue() == Double.POSITIVE_INFINITY ||
                num.doubleValue() == Double.NEGATIVE_INFINITY) {
            write("null");
        } else if (num.doubleValue() == 0.0) {
            write("0");
        } else {
            write(toCanonicalForm(num));
        }
    }

    private String toCanonicalForm(Number num) {
        double value = num.doubleValue();
        if (value == (long) value)
            return Long.toString((long) value);
        String str = Double.toString(value);
        if (str.contains("E") || str.contains("e")) {
            return String.format("%.15f", value).replaceAll("0*$", "").replaceAll("\\.$", "");
        }
        return str.replaceAll("0*$", "").replaceAll("\\.$", "");
    }

    private boolean needsQuoting(String str) {
        if (str.isEmpty())
            return true;
        if (str.trim().length() != str.length())
            return true;
        if (str.equals("true") || str.equals("false") || str.equals("null"))
            return true;
        if (str.matches("^-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?$"))
            return true;
        if (str.matches("^0\\d+$"))
            return true;
        if (str.contains(":") || str.contains("\"") || str.contains("\\"))
            return true;
        if (str.contains("[") || str.contains("]") || str.contains("{") || str.contains("}"))
            return true;
        if (str.contains("\n") || str.contains("\r") || str.contains("\t"))
            return true;
        if (str.startsWith("-"))
            return true;
        if (str.contains(String.valueOf(options.documentDelimiter().getValue())))
            return true;
        return false;
    }

    private String escapeString(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private void writeIndent(int depth) throws ToonException {
        for (int i = 0; i < depth; i++)
            write(indentStr);
    }

    private void write(String str) throws ToonException {
        try {
            writer.write(str);
        } catch (Exception e) {
            throw new ToonException("Write failed: " + e.getMessage());
        }
    }

    @Override
    public void close() throws ToonException {
        try {
            writer.close();
        } catch (Exception e) {
            throw new ToonException("Close failed: " + e.getMessage());
        }
    }
}
