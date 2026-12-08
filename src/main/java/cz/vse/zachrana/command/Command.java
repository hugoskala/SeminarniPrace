package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import java.util.List;

/** Rozhraní pro textové příkazy hráče. */
public interface Command {

    // Název příkazu bez diakritiky
    String getName();

    // Volitelné aliasy příkazu
    default List<String> getAliases() {
        return List.of();
    }

    // Popis příkazu pro nápovědu
    String getDescription();

    // Provede příkaz a vrátí textovou odpověď
    String execute(String[] args, GameState state);
}
