package co.vimagox.cimiento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A command's arguments: the words, the flags ({@code --json}) and the options with a value ({@code --dir x}). */
final class Args {

    /** What the person got wrong on the command line. */
    static final class UsageException extends Exception {
        private static final long serialVersionUID = 1L;

        UsageException(String message) {
            super(message);
        }
    }

    final List<String> words = new ArrayList<String>();
    private final Set<String> flags = new HashSet<String>();
    private final Map<String, String> options = new HashMap<String, String>();

    /**
     * Reads {@code args}; {@code flagNames} and {@code optionNames} are the ones the command takes. An option's value
     * is the next argument, or follows an equals sign: {@code --dir=x}.
     */
    static Args parse(List<String> args, Set<String> flagNames, Set<String> optionNames) throws UsageException {
        Args a = new Args();
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if (!arg.startsWith("--") || arg.equals("--")) {
                a.words.add(arg);
                continue;
            }
            String name = arg;
            String value = null;
            int eq = arg.indexOf('=');
            if (eq > 0) {
                name = arg.substring(0, eq);
                value = arg.substring(eq + 1);
            }
            if (flagNames.contains(name) && value == null) {
                a.flags.add(name);
            } else if (optionNames.contains(name)) {
                if (value == null) {
                    if (i + 1 >= args.size()) throw new UsageException(name + " needs a value");
                    value = args.get(++i);
                }
                a.options.put(name, value);
            } else {
                throw new UsageException("unknown option '" + arg + "'");
            }
        }
        return a;
    }

    boolean has(String flag) {
        return flags.contains(flag);
    }

    String option(String name) {
        return options.get(name);
    }
}
