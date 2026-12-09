package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;

public class MoveCommand implements Command {

    private final PuzzleRegistry puzzles;

    public MoveCommand(PuzzleRegistry puzzles) {
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "jdi";
    }

    @Override
    public List<String> getAliases() {
        return List.of("prejdi", "plav");
    }

    @Override
    public String getDescription() {
        return "Pohyb v rámci lokality nebo úseku (např. jdi vlevo, jdi vrak).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String target = CommandParser.joinArgs(args);
        String locationId = state.getCurrentLocationId();

        if (target.isEmpty()) {
            if (AtlantisDivePuzzle.PLANET_ID.equals(locationId)) {
                return "Při ponoru volíš odbočku příkazem 'vlevo' nebo 'vpravo' (nejdřív se ponoř příkazem 'ponor').";
            }
            if (BrrakisDesertPuzzle.PLANET_ID.equals(locationId)) {
                return "Kam chceš vyrazit? Za dunami leží tanker - napiš 'jdi vrak' (nebo 'jdi pisek').";
            }
            return "Mezi lodí a planetami se přesouváš příkazem 'let <cíl>' (např. 'let mustek' nebo 'mapa').";
        }

        if (AtlantisDivePuzzle.PLANET_ID.equals(locationId)
                || BrrakisDesertPuzzle.PLANET_ID.equals(locationId)) {
            Optional<PlanetPuzzle> puzzleOpt = puzzles.find(locationId);
            if (puzzleOpt.isPresent()) {
                return puzzleOpt.get().handleAction("jdi", target, state);
            }
        }

        return "Tímto směrem pokračovat nejde. Pro lety mezi můstkem a planetami použij příkaz 'let <cíl>'.";
    }
}
