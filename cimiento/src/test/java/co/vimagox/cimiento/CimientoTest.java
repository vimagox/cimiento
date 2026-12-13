package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.junit.Assert.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import org.junit.Test;

public class CimientoTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Cimiento.run(args, new PrintStream(out), new PrintStream(err));
    }

    private static String text(ByteArrayOutputStream bytes) throws UnsupportedEncodingException {
        return bytes.toString("UTF-8");
    }

    @Test
    public void noCommandShowsTheHelp() throws Exception {
        assertEquals(Cimiento.OK, run());
        assertThat(text(out), containsString("Usage: cimiento <command>"));
        assertThat(text(err), emptyString());
    }

    @Test
    public void versionNamesCimiento() throws Exception {
        assertEquals(Cimiento.OK, run("--version"));
        assertThat(text(out), containsString("cimiento "));
    }

    @Test
    public void anUnknownCommandIsAUsageError() throws Exception {
        assertEquals(Cimiento.USAGE, run("frobnicate"));
        assertThat(text(err), containsString("unknown command 'frobnicate'"));
        assertThat(text(out), emptyString());
    }
}
