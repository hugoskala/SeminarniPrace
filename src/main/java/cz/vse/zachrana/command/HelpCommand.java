package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class HelpCommand implements Command {

    private final Map<String, Command> commands;

    public HelpCommand(Map<String, Command> commands) {
        this.commands = commands;
    }

    @Override
    public String getName() {
        return "napoveda";
    }

    @Override
    public List<String> getAliases() {
        return List.of("help", "?");
    }

    @Override
    public String getDescription() {
        return "Zobrazí seznam dostupných příkazů.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (commands.isEmpty()) {
            return "Nejsou registrovány žádné příkazy.";
        }
        String list = commands.values().stream()
                .distinct()
                .map(cmd -> String.format("  %-12s - %s", cmd.getName(), cmd.getDescription()))
                .collect(Collectors.joining("\n"));
        return "Dostupné příkazy:\n" + list
                + "\n\nAkce pro překážky na planetách:\n"
                + String.format("  %-12s - %s\n", "vlevo/vpravo", "Směr pohybu při ponoru na planetě Atlantlis.")
                + String.format("  %-12s - %s\n", "zadej <kod>", "Zadá servisní kód na planetě Pyros.")
                + String.format("  %-12s - %s", "stiskni", "Stiskne kamennou desku v chrámu na planetě Cryonis (alias: mackni).");
    }
}
