package co.vimagox.cimiento;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The app template (templates/app/), as the build put it in the command line's resources. */
final class Template {

    private static final String ROOT = "/co/vimagox/cimiento/template/app/";

    /** The names the template uses, which a new app replaces with its own. */
    static final String NAME = "My App";
    static final String SLUG = "my-app";
    static final String PACKAGE = "com.example.app";
    static final String VENDOR = "Example";

    private Template() {
    }

    /** The template's files, as paths with forward slashes. */
    static List<String> paths() throws IOException {
        List<String> paths = new ArrayList<String>();
        BufferedReader in = new BufferedReader(new InputStreamReader(open("index.txt"), StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = in.readLine()) != null) if (!line.isEmpty()) paths.add(line);
        } finally {
            in.close();
        }
        return paths;
    }

    static byte[] read(String path) throws IOException {
        InputStream in = open(path);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    /** Whether the file is text, whose names a new app fills in; else its bytes are copied as they are. */
    static boolean isText(String path) {
        String p = path.toLowerCase();
        return !(p.endsWith(".png") || p.endsWith(".jar") || p.endsWith(".icns") || p.endsWith(".ico"));
    }

    /** Where a file is among the resources: a name that starts with a dot has _ before it, or Gradle leaves it out. */
    static String stored(String path) {
        StringBuilder out = new StringBuilder();
        for (String part : path.split("/")) {
            if (out.length() > 0) out.append('/');
            if (part.startsWith(".")) out.append('_');
            out.append(part);
        }
        return out.toString();
    }

    private static InputStream open(String path) throws IOException {
        InputStream in = Template.class.getResourceAsStream(ROOT + stored(path));
        if (in == null) throw new IOException("The template has no " + path + ": the command line was built without it");
        return in;
    }
}
