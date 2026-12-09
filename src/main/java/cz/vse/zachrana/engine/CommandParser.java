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
        String[] parts = normalized.split(" ");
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
}
