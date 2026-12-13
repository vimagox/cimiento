package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.Test;

public class GuideTest {

    private String run(String... args) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(Cimiento.OK, Cimiento.run(args, new PrintStream(out), System.err));
        return out.toString("UTF-8");
    }

    @Test
    public void theGuideNamesEveryCommand() throws Exception {
        String guide = run("guide");
        assertThat(guide, startsWith("# Cimiento: the guide"));
        assertThat(guide, containsString("cimiento new app"));
        assertThat(guide, containsString("cimiento doctor"));
    }

    @Test
    public void forAgentsItIsTheSameTextInJson() throws Exception {
        assertThat(run("guide", "--json"), containsString("\"guide\":\"# Cimiento: the guide\\n"));
    }
}
