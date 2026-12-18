//========================================================================
//Copyright 2007-2026 David Yu dyuproject@gmail.com
//------------------------------------------------------------------------
//Licensed under the Apache License, Version 2.0 (the "License");
//you may not use this file except in compliance with the License.
//You may obtain a copy of the License at
//http://www.apache.org/licenses/LICENSE-2.0
//Unless required by applicable law or agreed to in writing, software
//distributed under the License is distributed on an "AS IS" BASIS,
//WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//See the License for the specific language governing permissions and
//limitations under the License.
//========================================================================

package io.protostuff.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

import io.protostuff.LinkedBuffer;
import io.protostuff.ProtobufIOUtil;
import io.protostuff.Schema;

/**
 * Tests that a map value created by one of the JDK's immutable collection
 * factories (e.g. {@code Map.of}) survives a round trip instead of failing
 * with an {@link UnsupportedOperationException} when the deserializer
 * populates the resolved instance.
 *
 * @see <a href="https://github.com/protostuff/protostuff/issues/363">issue 363</a>
 */
public class ImmutableMapValueTest
{

    public static class PojoWithObjectMap
    {
        public Map<String, Object> map;
    }

    /**
     * Invokes the fixed-arity {@code Map.of} overload reflectively so this
     * test still compiles with the 1.8 javac target; returns null on a JDK
     * without the factory.
     */
    @SuppressWarnings("unchecked")
    private static <K, V> Map<K, V> newImmutableMap(Object... keyValuePairs)
    {
        Class<?>[] paramTypes = new Class<?>[keyValuePairs.length];
        for (int i = 0; i < paramTypes.length; i++)
            paramTypes[i] = Object.class;
        try
        {
            Method of = Map.class.getMethod("of", paramTypes);
            return (Map<K, V>) of.invoke(null, keyValuePairs);
        }
        catch (NoSuchMethodException e)
        {
            return null;
        }
        catch (Exception e)
        {
            throw new IllegalStateException(e);
        }
    }

    @Test
    public void testNestedImmutableMapValueRoundTrip()
    {
        Map<String, Object> nested = newImmutableMap("nested-key", "nested-value");
        assumeTrue("requires JDK 9+ for Map.of", nested != null);

        PojoWithObjectMap pojo = new PojoWithObjectMap();
        pojo.map = newImmutableMap("field", "value", "nested", nested);
        assumeTrue(pojo.map != null);

        Schema<PojoWithObjectMap> schema = RuntimeSchema.getSchema(
                PojoWithObjectMap.class);

        byte[] data = ProtobufIOUtil.toByteArray(pojo, schema,
                LinkedBuffer.allocate(512));

        PojoWithObjectMap parsed = schema.newMessage();
        ProtobufIOUtil.mergeFrom(data, parsed, schema);

        assertEquals(pojo.map, parsed.map);
        assertEquals("value", parsed.map.get("field"));

        @SuppressWarnings("unchecked")
        Map<String, Object> parsedNested = (Map<String, Object>) parsed.map
                .get("nested");
        assertEquals(1, parsedNested.size());
        assertEquals("nested-value", parsedNested.get("nested-key"));
    }

    @Test
    public void testMutableMapValuesKeepTheirClasses()
    {
        PojoWithObjectMap pojo = new PojoWithObjectMap();
        pojo.map = new LinkedHashMap<String, Object>();
        pojo.map.put("hash", new HashMap<String, Object>());
        ((Map<String, Object>) pojo.map.get("hash")).put("k1", "v1");
        pojo.map.put("tree", new TreeMap<String, Object>());
        ((Map<String, Object>) pojo.map.get("tree")).put("k2", "v2");

        Schema<PojoWithObjectMap> schema = RuntimeSchema.getSchema(
                PojoWithObjectMap.class);

        byte[] data = ProtobufIOUtil.toByteArray(pojo, schema,
                LinkedBuffer.allocate(512));

        PojoWithObjectMap parsed = schema.newMessage();
        ProtobufIOUtil.mergeFrom(data, parsed, schema);

        assertEquals(pojo.map, parsed.map);
        assertEquals(HashMap.class, parsed.map.get("hash").getClass());
        assertEquals(TreeMap.class, parsed.map.get("tree").getClass());
    }

    /**
     * A user-defined mutable map implementation must keep being instantiated
     * from its own class on deserialization.
     */
    public static class CustomHashMap<K, V> extends HashMap<K, V>
    {
    }

    @Test
    public void testCustomMutableMapValueKeepsItsClass()
    {
        PojoWithObjectMap pojo = new PojoWithObjectMap();
        pojo.map = new LinkedHashMap<String, Object>();
        pojo.map.put("custom", new CustomHashMap<String, Object>());
        ((Map<String, Object>) pojo.map.get("custom")).put("k3", "v3");

        Schema<PojoWithObjectMap> schema = RuntimeSchema.getSchema(
                PojoWithObjectMap.class);

        byte[] data = ProtobufIOUtil.toByteArray(pojo, schema,
                LinkedBuffer.allocate(512));

        PojoWithObjectMap parsed = schema.newMessage();
        ProtobufIOUtil.mergeFrom(data, parsed, schema);

        assertEquals(pojo.map, parsed.map);
        assertEquals(CustomHashMap.class, parsed.map.get("custom").getClass());
    }
}
