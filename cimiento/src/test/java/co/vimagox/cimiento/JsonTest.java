package co.vimagox.cimiento;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class JsonTest {

    @Test
    public void writesObjectsInOrderWithEscapes() {
        assertEquals("{\"a\":\"x\\\"y\\n\",\"b\":true,\"c\":[1,\"\\u0001\"],\"d\":null}",
                Json.write(Json.object("a", "x\"y\n", "b", true, "c", Arrays.asList(1, "\u0001"), "d", null)));
    }
}
