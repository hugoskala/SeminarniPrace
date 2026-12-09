package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.puzzle.AtlantlisDivePuzzle;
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
            return "Vyplave zpět na hladinu (na planetě Atlantlis).";
        }
        return "Ponoří se do zatopeného vraku (na planetě Atlantlis).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!AtlantlisDivePuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Ponořit nebo vyplavat se můžete jen na vodní planetě Atlantlis.";
        }
        return puzzles.find(AtlantlisDivePuzzle.PLANET_ID)
                .map(puzzle -> puzzle.handleAction(actionName, "", state))
                .orElse("Na této planetě se teď nelze ponořit.");
    }
}
