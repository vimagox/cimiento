package co.vimagox.cimiento;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Map;
import org.junit.Test;

public class JsonTest {

    @Test
    public void writesObjectsInOrderWithEscapes() {
        assertEquals("{\"a\":\"x\\\"y\\n\",\"b\":true,\"c\":[1,\"\\u0001\"],\"d\":null}",
                Json.write(Json.object("a", "x\"y\n", "b", true, "c", Arrays.asList(1, "\u0001"), "d", null)));
    }

    @Test
    public void readsWhatItWrites() {
        String text = "{\"a\":\"x\\\"y\\n\\u00e9\",\"b\":true,\"c\":[1,2.5,{}],\"d\":null}";
        Object read = Json.parse(" " + text + "\n");
        assertEquals(Long.valueOf(1), ((java.util.List<?>) ((Map<?, ?>) read).get("c")).get(0));
        assertEquals("x\"y\n\u00e9", ((Map<?, ?>) read).get("a"));
        assertEquals(text.replace("\\u00e9", "\u00e9"), Json.write(read));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesWhatIsNotJson() {
        Json.parse("{\"a\":1,}");
    }
}
