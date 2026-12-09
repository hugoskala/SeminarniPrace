package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.puzzle.AtlantlisDivePuzzle;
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
        return "Pohyb v rámci lokality nebo úseku (např. jdi vlevo, jdi pisek).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String target = CommandParser.joinArgs(args);
        if (target.isEmpty()) {
            return "Kam chcete jít? Zadejte směr nebo cíl (např. jdi vlevo, jdi pisek).";
        }

        String locationId = state.getCurrentLocationId();
        if (AtlantlisDivePuzzle.PLANET_ID.equals(locationId)
                || BrrakisDesertPuzzle.PLANET_ID.equals(locationId)) {
            Optional<PlanetPuzzle> puzzleOpt = puzzles.find(locationId);
            if (puzzleOpt.isPresent()) {
                return puzzleOpt.get().handleAction("jdi", target, state);
            }
        }

        return "Tímto směrem nelze pokračovat. Pro cestování mezi můstkem a planetami použijte příkaz let.";
    }
}
