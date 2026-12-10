package cz.vse.zachrana.engine;

import java.util.Arrays;

public class CommandParser {

    public record ParsedCommand(String name, String[] args) {

        public boolean isEmpty() {
            return name == null || name.isEmpty();
        }
    }

    public ParsedCommand parse(String line) {
        String normalized = TextNormalizer.normalize(line);
        if (normalized.isEmpty()) {
            return new ParsedCommand("", new String[0]);
        }
        String[] parts = normalized.split("git");
        String commandName = parts[0];
        String[] args = parts.length > 1
                ? Arrays.copyOfRange(parts, 1, parts.length)
                : new String[0];
        return new ParsedCommand(commandName, args);
    }

    public static String joinArgs(String[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        return String.join(" ", args).trim();
    }

    // Vrátí původní argumenty za názvem příkazu bez odstranění velikosti písmen a diakritiky (pro cesty k souborům)
    public static String[] extractRawArgs(String line) {
        if (line == null) {
            return new String[0];
        }
        String trimmed = line.trim();
        int spaceIdx = -1;
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isWhitespace(trimmed.charAt(i))) {
                spaceIdx = i;
                break;
            }
        }
        if (spaceIdx < 0) {
            return new String[0];
        }
        String rest = trimmed.substring(spaceIdx + 1).trim();
        return rest.isEmpty() ? new String[0] : new String[]{rest};
    }
}
