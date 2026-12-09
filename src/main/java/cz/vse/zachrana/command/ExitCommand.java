package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

import java.util.List;

public class ExitCommand implements Command {

    @Override
    public String getName() {
        return "konec";
    }

    @Override
    public List<String> getAliases() {
        return List.of("exit", "quit");
    }

    @Override
    public String getDescription() {
        return "Ukončí hru.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        state.setStatus(GameStatus.EXITED);
        return "Ukončuješ palubní systémy. Na shledanou, pilote.";
    }
}
