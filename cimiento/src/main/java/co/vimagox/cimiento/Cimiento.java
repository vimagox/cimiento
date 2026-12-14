package co.vimagox.cimiento;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;

/** The command line: {@code cimiento <command>}. Its commands come phase by phase (PLAN.md). */
public final class Cimiento {

    /** Success. */
    public static final int OK = 0;
    /** The command ran and found a problem: a conflict, a missing translation. */
    public static final int PROBLEMS = 1;
    /** The command line was wrong: an unknown command or option. */
    public static final int USAGE = 2;
    /** Something failed that is not the command line's fault: a file that could not be read or written. */
    public static final int FAILED = 3;

    private static final String HELP = String.join("\n",
            "Usage: cimiento <command>",
            "",
            "Commands:",
            "  new app <name>   a new app's repository, from the template",
            "                   --dir <folder>  --id <reversed.domain.name>  --vendor <name>  --dry-run  --json",
            "  add language <tag>",
            "                   the app's words in a language (fr, pt-BR), each key marked to translate",
            "                   --dir <folder>  --dry-run  --json",
            "  package          the app's installers for this system (./gradlew :app:package), not signed",
            "                   --dir <folder>  --type <dmg|pkg|msi|exe|deb|rpm,...>  --dry-run  --json",
            "  doctor           what is missing or out of date: Java, tools, the app's names, icon and translations",
            "                   --dir <folder>  --json",
            "  guide            the guide for people and agents (--json)",
            "  mcp              the commands as an MCP server on stdin and stdout, for agents",
            "  help             this text",
            "  version          Cimiento's version",
            "",
            "Exit codes: 0 done, 1 a problem found, 2 a wrong command line, 3 a failure.",
            "");

    private Cimiento() {
    }

    /**
     * The {@code cimiento} command: runs one command and exits with its code.
     *
     * @param args the command and its arguments
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Runs one command.
     *
     * @param args the command and its arguments, as on the command line
     * @param out where the command's answer goes
     * @param err where its complaints go
     * @return the exit code: {@link #OK}, {@link #PROBLEMS}, {@link #USAGE} or {@link #FAILED}
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        List<String> all = Arrays.asList(args);
        String command = all.isEmpty() ? "help" : all.get(0);
        List<String> rest = all.isEmpty() ? all : all.subList(1, all.size());
        try {
            switch (command) {
                case "help":
                case "-h":
                case "--help":
                    out.print(HELP);
                    return OK;
                case "version":
                case "--version":
                    out.println("cimiento " + version());
                    return OK;
                case "guide":
                    return Guide.run(rest, out);
                case "doctor":
                    return Doctor.run(rest, out);
                case "add":
                    if (rest.isEmpty() || !rest.get(0).equals("language")) {
                        throw new Args.UsageException("add takes a language: cimiento add language <tag>");
                    }
                    return AddLanguage.run(rest.subList(1, rest.size()), out);
                case "mcp":
                    return Mcp.run(rest, System.in, out, err);
                case "package":
                    return Package.run(rest, out, err);
                case "new":
                    if (rest.isEmpty() || !rest.get(0).equals("app")) {
                        throw new Args.UsageException("new makes an app: cimiento new app <name>");
                    }
                    return NewApp.run(rest.subList(1, rest.size()), out, err);
                default:
                    throw new Args.UsageException("unknown command '" + command + "'");
            }
        } catch (Args.UsageException e) {
            err.println("cimiento: " + e.getMessage() + ". See 'cimiento help'.");
            return USAGE;
        } catch (IOException e) {
            err.println("cimiento: " + e.getMessage());
            return FAILED;
        }
    }

    /** The version in the jar's manifest; "dev" when run from classes. */
    static String version() {
        String v = Cimiento.class.getPackage().getImplementationVersion();
        return v == null ? "dev" : v;
    }
}
