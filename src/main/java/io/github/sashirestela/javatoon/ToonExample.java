package io.github.sashirestela.javatoon;

import java.util.*;

public class ToonExample {
    
    public static void main(String[] args) throws ToonException {
        System.out.println("=== TOON Format Examples ===\n");
        
        // Example 1: Simple Object
        example1_SimpleObject();
        
        // Example 2: Nested Object
        example2_NestedObject();
        
        // Example 3: Primitive Array
        example3_PrimitiveArray();
        
        // Example 4: Tabular Array
        example4_TabularArray();
        
        // Example 5: Mixed Array
        example5_MixedArray();
        
        // Example 6: Objects as List Items
        example6_ObjectsAsListItems();
        
        // Example 7: Delimiter Variations
        example7_DelimiterVariations();
        
        // Example 8: Strict Mode Errors
        example8_StrictModeErrors();
        
        // Example 9: Key Folding
        example9_KeyFolding();
        
        // Example 10: Path Expansion
        example10_PathExpansion();
    }
    
    static void example1_SimpleObject() throws ToonException {
        System.out.println("1. Simple Object:");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", 123);
        data.put("name", "Ada");
        data.put("active", true);
        
        String toon = ToonEncoder.encode(data);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example2_NestedObject() throws ToonException {
        System.out.println("2. Nested Object:");
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", 123);
        user.put("name", "Ada");
        
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("user", user);
        root.put("permissions", Arrays.asList("admin", "dba", "devops"));
        
        String toon = ToonEncoder.encode(root);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example3_PrimitiveArray() throws ToonException {
        System.out.println("3. Primitive Array:");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("tags", Arrays.asList("admin", "ops", "dev"));
        
        String toon = ToonEncoder.encode(data);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example4_TabularArray() throws ToonException {
        System.out.println("4. Tabular Array:");
        List<Map<String, Object>> items = new ArrayList<>();
        
        Map<String, Object> item1 = new LinkedHashMap<>();
        item1.put("sku", "A1");
        item1.put("qty", 2);
        item1.put("price", 9.99);
        items.add(item1);
        
        Map<String, Object> item2 = new LinkedHashMap<>();
        item2.put("sku", "B2");
        item2.put("qty", 1);
        item2.put("price", 14.5);
        items.add(item2);
        
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        
        String toon = ToonEncoder.encode(data);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example5_MixedArray() throws ToonException {
        System.out.println("5. Mixed Array:");
        List<Object> items = new ArrayList<>();
        items.add(1);
        
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("a", 1);
        obj.put("b", 2);
        items.add(obj);
        
        items.add("text");

        Map<String, Object> obj1 = new LinkedHashMap<>();
        obj1.put("places", Arrays.asList("1st", "2nd", "3rd", "4th"));
        items.add(obj1);
        
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        
        String toon = ToonEncoder.encode(data);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example6_ObjectsAsListItems() throws ToonException {
        System.out.println("6. Objects as List Items:");
        List<Map<String, Object>> items = new ArrayList<>();
        
        Map<String, Object> item1 = new LinkedHashMap<>();
        item1.put("id", 1);
        item1.put("name", "First");
        items.add(item1);
        
        Map<String, Object> item2 = new LinkedHashMap<>();
        item2.put("id", 2);
        item2.put("name", "Second");
        item2.put("extra", true);
        items.add(item2);
        
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        
        String toon = ToonEncoder.encode(data);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example7_DelimiterVariations() throws ToonException {
        System.out.println("7. Delimiter Variations:");
        List<Map<String, Object>> items = new ArrayList<>();
        
        Map<String, Object> item1 = new LinkedHashMap<>();
        item1.put("sku", "A1");
        item1.put("name", "Widget");
        item1.put("qty", 2);
        items.add(item1);
        
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        
        // Tab delimiter
        ToonOptions tabOptions = new ToonOptions.Builder()
            .documentDelimiter(ToonOptions.Delimiter.TAB)
            .build();
        
        String toonTab = ToonEncoder.encode(data, tabOptions);
        System.out.println("Tab-delimited:");
        System.out.println(toonTab);
        
        // Pipe delimiter
        ToonOptions pipeOptions = new ToonOptions.Builder()
            .documentDelimiter(ToonOptions.Delimiter.PIPE)
            .build();
        
        List<String> tags = Arrays.asList("reading", "gaming", "coding");
        Map<String, Object> tagData = new LinkedHashMap<>();
        tagData.put("tags", tags);
        
        String toonPipe = ToonEncoder.encode(tagData, pipeOptions);
        System.out.println("Pipe-delimited:");
        System.out.println(toonPipe + "\n");
    }
    
    static void example8_StrictModeErrors() {
        System.out.println("8. Strict Mode Errors:");
        
        // Invalid TOON: missing colon
        String invalidToon = "key value\n";
        
        try {
            ToonDecoder.decodeObject(invalidToon);
        } catch (ToonException e) {
            System.out.println("Caught expected error: " + e.getMessage());
        }
        
        // Invalid TOON: unterminated string
        String invalidToon2 = "name: \"unterminated\n";
        
        try {
            ToonDecoder.decodeObject(invalidToon2);
        } catch (ToonException e) {
            System.out.println("Caught expected error: " + e.getMessage() + "\n");
        }
    }
    
    static void example9_KeyFolding() throws ToonException {
        System.out.println("9. Key Folding:");
        
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, Object> a = new LinkedHashMap<>();
        Map<String, Object> b = new LinkedHashMap<>();
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("value", 1);
        b.put("c", c);
        a.put("b", b);
        data.put("a", a);
        
        ToonOptions foldingOptions = new ToonOptions.Builder()
            .keyFoldingMode(ToonOptions.KeyFoldingMode.SAFE)
            .expandPathsMode(ToonOptions.PathExpansionMode.SAFE)
            .flattenDepth(Integer.MAX_VALUE)
            .build();
        
        String toon = ToonEncoder.encode(data, foldingOptions);
        System.out.println(toon);
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon, foldingOptions);
        System.out.println("Decoded: " + decoded + "\n");
    }
    
    static void example10_PathExpansion() throws ToonException {
        System.out.println("10. Path Expansion:");
        
        String toon = "data.meta.items[2]: a,b\n";
        System.out.println("Input TOON:");
        System.out.println(toon);
        
        ToonOptions expansionOptions = new ToonOptions.Builder()
            .keyFoldingMode(ToonOptions.KeyFoldingMode.SAFE)
            .expandPathsMode(ToonOptions.PathExpansionMode.SAFE)
            .flattenDepth(Integer.MAX_VALUE)
            .build();
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon, expansionOptions);
        System.out.println("Decoded with path expansion: " + decoded);
    }
}
