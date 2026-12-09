package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class TalkCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public TalkCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "mluv";
    }

    @Override
    public List<String> getAliases() {
        return List.of("promluv", "rekni", "zeptej");
    }

    @Override
    public String getDescription() {
        return "Zahájí rozhovor s postavou v aktuální lokalitě.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String locationId = state.getCurrentLocationId();
        List<Npc> npcsHere = world.getNpcsAt(locationId);
        if (npcsHere.isEmpty()) {
            return "Tady není nikdo, s kým by sis mohl promluvit.";
        }

        List<Npc> talkableHere = npcsHere.stream()
                .filter(npc -> !npc.isHostile())
                .toList();

        String target = CommandParser.joinArgs(args);
        if (target.isEmpty()) {
            if (talkableHere.size() == 1) {
                target = talkableHere.get(0).getId();
            } else {
                String names = talkableHere.stream().map(Npc::getName).collect(Collectors.joining(", "));
                return "S kým chceš mluvit? Jsou tu: " + names + ".";
            }
        }

        String finalTarget = target;
        Optional<Npc> matchedNpc = npcsHere.stream()
                .filter(npc -> npc.matchesName(finalTarget))
                .findFirst();

        if (matchedNpc.isPresent()
                && (matchedNpc.get().isHostile() || "dron".equals(matchedNpc.get().getId()))) {
            return matchedNpc.get().getName() + ": " + matchedNpc.get().getDialogueFor(state);
        }

        if (hasDialoguePuzzle(locationId)) {
            String puzzleTarget = matchedNpc.map(Npc::getId).orElse(target);
            return puzzles.find(locationId)
                    .map(puzzle -> puzzle.handleAction("mluv", puzzleTarget, state))
                    .orElse("S touto postavou teď mluvit nejde.");
        }

        if (matchedNpc.isPresent()) {
            Npc npc = matchedNpc.get();
            if (npc.getGrantsFlag() != null && !npc.getGrantsFlag().isBlank()) {
                state.addFlag(npc.getGrantsFlag());
            }
            return npc.getName() + ": " + npc.getDialogueFor(state);
        }

        String names = talkableHere.stream().map(Npc::getName).collect(Collectors.joining(", "));
        return "Postava '" + target + "' tady není. Můžeš oslovit: " + names + ".";
    }

    private boolean hasDialoguePuzzle(String locationId) {
        return AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                || PyrosDronePuzzle.PLANET_ID.equals(locationId)
                || CryonisTemplePuzzle.PLANET_ID.equals(locationId)
                || BrrakisDesertPuzzle.PLANET_ID.equals(locationId);
    }
}
