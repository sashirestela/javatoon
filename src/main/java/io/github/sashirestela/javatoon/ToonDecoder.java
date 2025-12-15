package io.github.sashirestela.javatoon;

import java.util.*;

/**
 * Main decoder class for TOON format - Fixed Version
 */
public class ToonDecoder {
    
    public static Object decode(String input) throws ToonException {
        return decode(input, ToonOptions.DEFAULT);
    }
    
    public static Object decode(String input, ToonOptions options) throws ToonException {
        ToonTokenizer tokenizer = new ToonTokenizer(input, options);
        List<ToonToken> tokens = tokenizer.tokenize();
        
        ToonParser parser = new ToonParser(tokens, options);
        Object result = parser.parse();
        
        if (options.expandPathsMode() == ToonOptions.PathExpansionMode.SAFE) {
            try {
                result = expandPaths(result, options);
            } catch (ToonException e) {
                throw new ToonException("Path expansion failed: " + e.getMessage());
            }
        }
        
        return result;
    }
    
    @SuppressWarnings("unchecked")
    public static Map<String, Object> decodeObject(String input) throws ToonException {
        Object result = decode(input);
        if (!(result instanceof Map)) {
            throw new ToonException("Root element is not an object");
        }
        return (Map<String, Object>) result;
    }
    
    @SuppressWarnings("unchecked")
    public static Map<String, Object> decodeObject(String input, ToonOptions options) throws ToonException {
        Object result = decode(input, options);
        if (!(result instanceof Map)) {
            throw new ToonException("Root element is not an object");
        }
        return (Map<String, Object>) result;
    }
    
    @SuppressWarnings("unchecked")
    public static List<Object> decodeArray(String input) throws ToonException {
        Object result = decode(input);
        if (!(result instanceof List)) {
            throw new ToonException("Root element is not an array");
        }
        return (List<Object>) result;
    }
    
    @SuppressWarnings("unchecked")
    private static Object expandPaths(Object obj, ToonOptions options) throws ToonException {
        if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            Map<String, Object> expanded = new LinkedHashMap<>();
            
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                String key = entry.getKey();
                Object value = expandPaths(entry.getValue(), options);
                
                if (key.contains(".")) {
                    String[] segments = key.split("\\.");
                    boolean allValid = true;
                    for (String seg : segments) {
                        if (!seg.matches("^[A-Za-z_][A-Za-z0-9_]*$")) {
                            allValid = false;
                            break;
                        }
                    }
                    
                    if (allValid) {
                        mergePath(expanded, segments, value, options);
                    } else {
                        expanded.put(key, value);
                    }
                } else {
                    expanded.put(key, value);
                }
            }
            return expanded;
        } else if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            List<Object> expandedList = new ArrayList<>();
            for (Object item : list) {
                expandedList.add(expandPaths(item, options));
            }
            return expandedList;
        }
        return obj;
    }
    
    @SuppressWarnings("unchecked")
    private static void mergePath(Map<String, Object> root, String[] segments, Object value, ToonOptions options) throws ToonException {
        Map<String, Object> current = root;
        for (int i = 0; i < segments.length - 1; i++) {
            String segment = segments[i];
            Object next = current.get(segment);
            if (next instanceof Map) {
                current = (Map<String, Object>) next;
            } else if (next == null) {
                Map<String, Object> newMap = new LinkedHashMap<>();
                current.put(segment, newMap);
                current = newMap;
            } else {
                if (options.strictMode()) {
                    throw new ToonException("Path expansion conflict at '" + segment + "'");
                }
                return;
            }
        }
        current.put(segments[segments.length - 1], value);
    }
}
