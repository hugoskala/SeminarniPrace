package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

public class DiveCommand implements Command {

    private final String actionName;
    private final PuzzleRegistry puzzles;

    public DiveCommand(String actionName, PuzzleRegistry puzzles) {
        this.actionName = actionName;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return actionName;
    }

    @Override
    public String getDescription() {
        if ("vyplav".equals(actionName)) {
            return "Vyplave zpět na hladinu (na planetě Atlantis).";
        }
        return "Ponoří se do zatopeného vraku (na planetě Atlantis).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!AtlantisDivePuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Ponořit nebo vyplavat se můžeš jen v oceánu na planetě Atlantis.";
        }
        return puzzles.find(AtlantisDivePuzzle.PLANET_ID)
                .map(puzzle -> puzzle.handleAction(actionName, "", state))
                .orElse("Na této planetě se teď ponořit nejde.");
    }
}
