package co.vimagox.cimiento;

import java.io.PrintStream;

/** The command line: {@code cimiento <command>}. Its commands come phase by phase (PLAN.md). */
public final class Cimiento {

    /** Success. */
    public static final int OK = 0;
    /** The command line was wrong: an unknown command or option. */
    public static final int USAGE = 2;

    private static final String HELP = String.join("\n",
            "Usage: cimiento <command>",
            "",
            "Commands:",
            "  help        this text",
            "  version     Cimiento's version",
            "");

    private Cimiento() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /** Runs one command; returns the exit code. */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        String command = args.length == 0 ? "help" : args[0];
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
            default:
                err.println("cimiento: unknown command '" + command + "'. See 'cimiento help'.");
                return USAGE;
        }
    }

    /** The version in the jar's manifest; "dev" when run from classes. */
    static String version() {
        String v = Cimiento.class.getPackage().getImplementationVersion();
        return v == null ? "dev" : v;
    }
}
