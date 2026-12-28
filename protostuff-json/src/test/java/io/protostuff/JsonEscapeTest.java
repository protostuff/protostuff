//========================================================================
//Copyright 2007-2010 David Yu dyuproject@gmail.com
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

package io.protostuff;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;

import io.protostuff.StringSerializer.STRING;

/**
 * Json escape test
 * 
 * @author David Yu
 * @created Oct 10, 2010
 */
public class JsonEscapeTest extends AbstractTest
{

    static final String ESCAPE_TARGET = "a\u0008\u0009\u000B\r\n\f\t\b\"\\";

    // 2-byte, 3-byte and 4-byte (surrogate pair) utf8 chars mixed with chars that need escaping
    static final String NON_ASCII_TARGET = "a\u00E9\"\u20AC\n\uD83D\uDE00\\b";

    static final String NON_ASCII_JSON = "{\"someInt\":1,\"someString\":\"a\u00E9\\\"\u20AC\\n\uD83D\uDE00\\\\b\"}";

    public void testFoo() throws Exception
    {
        Bar bar = new Bar();
        bar.setSomeInt(1);
        bar.setSomeBytes(ByteString.copyFromUtf8(ESCAPE_TARGET));
        bar.setSomeString(ESCAPE_TARGET);

        ArrayList<Bar> bars = new ArrayList<Bar>();
        bars.add(bar);
        bars.add(bar);

        ArrayList<String> strings = new ArrayList<String>();
        strings.add(ESCAPE_TARGET);
        strings.add("");
        strings.add(ESCAPE_TARGET);

        Foo foo = new Foo();
        foo.setSomeBar(bars);
        foo.setSomeString(strings);

        byte[] protostuff = ProtostuffIOUtil.toByteArray(foo, foo.cachedSchema(), buf());

        byte[] json = JsonIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Foo.getPipeSchema(), false);

        byte[] json2 = JsonXIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Foo.getPipeSchema(), false, buf());

        assertTrue(json.length == json2.length);

        String strJson = STRING.deser(json);
        String strJson2 = STRING.deser(json2);

        assertEquals(strJson, strJson2);

        System.err.println(strJson);
        System.err.println(strJson2);
    }

    public void testBar() throws Exception
    {
        Bar bar = new Bar();
        bar.setSomeInt(1);
        bar.setSomeBytes(ByteString.copyFromUtf8(ESCAPE_TARGET));
        bar.setSomeString(ESCAPE_TARGET);

        byte[] protostuff = ProtostuffIOUtil.toByteArray(bar, bar.cachedSchema(), buf());

        byte[] json = JsonIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Bar.getPipeSchema(), false);

        byte[] json2 = JsonXIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Bar.getPipeSchema(), false, buf());

        assertTrue(json.length == json2.length);

        String strJson = STRING.deser(json);
        String strJson2 = STRING.deser(json2);

        assertEquals(strJson, strJson2);

        System.err.println(strJson);
        System.err.println(strJson2);
    }

    public void testNonAsciiString() throws Exception
    {
        Bar bar = new Bar();
        bar.setSomeInt(1);
        bar.setSomeString(NON_ASCII_TARGET);

        byte[] expected = NON_ASCII_JSON.getBytes("UTF-8");

        byte[] json = JsonXIOUtil.toByteArray(bar, bar.cachedSchema(), false, buf());

        assertEquals(NON_ASCII_JSON, new String(json, "UTF-8"));
        assertTrue(Arrays.equals(expected, json));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JsonXIOUtil.writeTo(out, bar, bar.cachedSchema(), false, buf());
        assertTrue(Arrays.equals(expected, out.toByteArray()));

        Bar parsedBar = new Bar();
        JsonIOUtil.mergeFrom(json, parsedBar, parsedBar.cachedSchema(), false);
        assertEquals(NON_ASCII_TARGET, parsedBar.getSomeString());
    }

    public void testNonAsciiStringFromPipe() throws Exception
    {
        Bar bar = new Bar();
        bar.setSomeInt(1);
        bar.setSomeString(NON_ASCII_TARGET);

        byte[] protostuff = ProtostuffIOUtil.toByteArray(bar, bar.cachedSchema(), buf());

        byte[] json = JsonIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Bar.getPipeSchema(), false);

        byte[] json2 = JsonXIOUtil.toByteArray(ProtostuffIOUtil.newPipe(protostuff),
                Bar.getPipeSchema(), false, buf());

        assertEquals(new String(json, "UTF-8"), new String(json2, "UTF-8"));
        assertTrue(Arrays.equals(json, json2));

        Bar parsedBar = new Bar();
        JsonIOUtil.mergeFrom(json2, parsedBar, parsedBar.cachedSchema(), false);
        assertEquals(NON_ASCII_TARGET, parsedBar.getSomeString());
    }

}
