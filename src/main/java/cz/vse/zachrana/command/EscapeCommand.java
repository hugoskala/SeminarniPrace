package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

import java.util.List;

public class EscapeCommand implements Command {

    @Override
    public String getName() {
        return "odlet";
    }

    @Override
    public List<String> getAliases() {
        return List.of("unik");
    }

    @Override
    public String getDescription() {
        return "Opustí soustavu (vyžaduje opravený superpohon a alespoň 1 jednotku paliva).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!GameState.START_LOCATION_ID.equals(state.getCurrentLocationId())) {
            return "Odletět ze soustavy můžete jen z Lodního můstku.";
        }
        if (!state.isDriveRepaired()) {
            return "Superpohon ještě není opravený. Nejprve získejte 4 součástky a použijte příkaz oprav.";
        }
        if (state.getFuel() < 1) {
            return "Nemáte palivo na finální start ze soustavy.";
        }

        state.consumeFuel(1);
        state.setStatus(GameStatus.VICTORY);
        return "Superpohon se rozběhl na plný výkon a loď vyrazila do hyperprostoru. "
                + "Úspěšně jste unikli z neznámé soustavy!";
    }
}
