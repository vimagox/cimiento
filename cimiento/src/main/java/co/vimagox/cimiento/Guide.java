package co.vimagox.cimiento;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** {@code cimiento guide}: the guide for people and agents, the same text. */
final class Guide {

    private Guide() {
    }

    static String text() throws IOException {
        java.io.InputStream in = Guide.class.getResourceAsStream("guide.md");
        if (in == null) throw new IOException("The guide is missing: the command line was built without it");
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }

    /** {@code guide [--json]} */
    static int run(List<String> args, PrintStream out) throws Args.UsageException, IOException {
        Args a = Args.parse(args, new HashSet<String>(Arrays.asList("--json")), Collections.<String>emptySet());
        if (!a.words.isEmpty()) throw new Args.UsageException("guide takes no words, only --json");
        if (a.has("--json")) out.println(Json.write(Json.object("command", "guide", "ok", true, "guide", text())));
        else out.print(text());
        return Cimiento.OK;
    }
}
