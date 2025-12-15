package io.github.sashirestela.javatoon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class ToonComplianceTest {
    
    @Test
    void testSimpleObjectRoundTrip() throws ToonException {
        // Section 8: Objects
        String toon = "id: 123\nname: Ada\nactive: true\n";
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        
        assertEquals(123L, decoded.get("id"));
        assertEquals("Ada", decoded.get("name"));
        assertEquals(true, decoded.get("active"));
        
        String encoded = ToonEncoder.encode(decoded);
        assertEquals(toon, encoded);
    }
    
    @Test
    void testPrimitiveArray() throws ToonException {
        // Section 9.1: Primitive Arrays
        String toon = "tags[3]: admin,ops,dev\n";
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        
        @SuppressWarnings("unchecked")
        List<Object> tags = (List<Object>) decoded.get("tags");
        assertEquals(3, tags.size());
        assertEquals("admin", tags.get(0));
        assertEquals("ops", tags.get(1));
        assertEquals("dev", tags.get(2));
    }
    
    @Test
    void testTabularArray() throws ToonException {
        // Section 9.3: Tabular Arrays
        String toon = "items[2]{sku,qty,price}:\n  A1,2,9.99\n  B2,1,14.5\n";
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) decoded.get("items");
        assertEquals(2, items.size());
        assertEquals("A1", items.get(0).get("sku"));
        assertEquals(2L, items.get(0).get("qty"));
        assertEquals(9.99, (Double) items.get(0).get("price"), 0.001);
    }
    
    @Test
    void testCanonicalNumberFormat() throws ToonException {
        // Section 2: Canonical Number Format
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("large", 1000000);
        data.put("decimal", 1.5);
        data.put("zero", 0);
        
        String toon = ToonEncoder.encode(data);
        
        // Should not contain exponent notation
        assertFalse(toon.contains("E"));
        // Should not have trailing zeros
        assertFalse(toon.contains("1.5000"));
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        assertEquals(1000000L, decoded.get("large"));
        assertEquals(1.5, (Double) decoded.get("decimal"), 0.001);
        assertEquals(0L, decoded.get("zero"));
    }
    
    @Test
    void testStrictModeArrayLengthMismatch() {
        // Section 14.1: Array Count Mismatch
        String toon = "items[3]{id,name}:\n  1,Alice\n  2,Bob\n";
        
        ToonOptions strictOptions = new ToonOptions.Builder().strictMode(true).build();
        
        ToonException exception = assertThrows(ToonException.class, () -> {
            ToonDecoder.decodeObject(toon, strictOptions);
        });
        
        assertTrue(exception.getMessage().contains("length mismatch"));
    }
    
    @Test
    void testQuotingRules() throws ToonException {
        // Section 7.2: Quoting Rules
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("empty", "");
        data.put("with space", "hello world");
        data.put("keyword", "true");
        data.put("numeric", "42");
        data.put("structural", "key:value");
        
        String toon = ToonEncoder.encode(data);
        
        // All these values should be quoted
        assertTrue(toon.contains("\"\""));
        assertTrue(toon.contains("\"with space\": hello world"));
        assertTrue(toon.contains("keyword: \"true\""));
        assertTrue(toon.contains("numeric: \"42\""));
        assertTrue(toon.contains("structural: \"key:value\""));
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        assertEquals("", decoded.get("empty"));
        assertEquals("hello world", decoded.get("with space"));
    }
    
    @Test
    void testKeyFolding() throws ToonException {
        // Section 13.4: Key Folding
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, Object> a = new LinkedHashMap<>();
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("c", 1);
        a.put("b", b);
        data.put("a", a);
        
        ToonOptions foldingOptions = new ToonOptions.Builder()
            .keyFoldingMode(ToonOptions.KeyFoldingMode.SAFE)
            .expandPathsMode(ToonOptions.PathExpansionMode.SAFE)
            .flattenDepth(Integer.MAX_VALUE)
            .build();
        
        String toon = ToonEncoder.encode(data, foldingOptions);
        
        // Should produce folded notation
        assertTrue(toon.contains("a.b.c: 1"));
        
        Map<String, Object> decoded = ToonDecoder.decodeObject(toon);
        assertEquals(1L, decoded.get("a.b.c"));
    }
}
