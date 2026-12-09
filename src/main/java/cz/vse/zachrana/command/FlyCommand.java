package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantlisDivePuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;

public class FlyCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public FlyCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "let";
    }

    @Override
    public List<String> getAliases() {
        return List.of("letet");
    }

    @Override
    public String getDescription() {
        return "Letí z Lodního můstku na planetu (-1 palivo) nebo zpět na můstek (0 paliva).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String targetQuery = CommandParser.joinArgs(args);
        if (targetQuery.isEmpty()) {
            return "Kam chcete letět? Použijte například: let atlantlis nebo let mustek.";
        }

        Optional<Location> targetOpt = resolveLocation(targetQuery);
        if (targetOpt.isEmpty()) {
            return "Neznámý cíl letu: " + targetQuery + ". Použijte příkaz mapa pro přehled planet.";
        }

        Location target = targetOpt.get();
        String currentId = state.getCurrentLocationId();

        if (currentId.equals(target.getId())) {
            return "Už se nacházíte v lokalitě " + target.getName() + ".";
        }

        if (GameState.START_LOCATION_ID.equals(target.getId())) {
            if (AmazonVirusPuzzle.PLANET_ID.equals(currentId)
                    && state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                    && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
                return "Kmen Amazonek vás drží v zajetí. Nejprve musíte vyléčit nákazu, než vás pustí zpět na loď.";
            }
            if (AtlantlisDivePuzzle.PLANET_ID.equals(currentId)) {
                puzzles.find(AtlantlisDivePuzzle.PLANET_ID)
                        .ifPresent(puzzle -> puzzle.handleAction("vyplav", "", state));
            }
            state.setCurrentLocationId(GameState.START_LOCATION_ID);
            state.setOxygen(GameState.MAX_OXYGEN);
            return "Vrátili jste se zpět na " + target.getName() + ".\n"
                    + target.getDescription()
                    + "\nPalivo: " + state.getFuel();
        }

        if (!GameState.START_LOCATION_ID.equals(currentId)) {
            return "Přímý let mezi planetami není možný. Nejprve se vraťte na Lodní můstek (let mustek).";
        }

        if (target.isRequiresProtection() && !state.getInventory().hasProtection()) {
            return "Na planetu " + target.getName() + " nelze přistát bez Termoizolačního pláště. "
                    + "Extrémní podmínky by vás okamžitě zabily.";
        }

        if (state.getFuel() < 1) {
            return "Nemáte dostatek paliva k letu na planetu " + target.getName() + ".";
        }

        state.consumeFuel(1);
        state.setCurrentLocationId(target.getId());
        state.setOxygen(GameState.MAX_OXYGEN);

        StringBuilder response = new StringBuilder();
        response.append("Přelétáte na planetu ").append(target.getName()).append(".\n")
                .append(target.getDescription())
                .append("\nZbývající palivo: ").append(state.getFuel());

        if (AmazonVirusPuzzle.PLANET_ID.equals(target.getId())
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)) {
            Optional<PlanetPuzzle> amazonPuzzle = puzzles.find(AmazonVirusPuzzle.PLANET_ID);
            if (amazonPuzzle.isPresent()) {
                response.append("\n").append(amazonPuzzle.get().handleAction("pristani", "", state));
            }
        }

        return response.toString();
    }

    private Optional<Location> resolveLocation(String query) {
        Optional<Location> direct = world.findLocationByName(query);
        if (direct.isPresent()) {
            return direct;
        }
        String normalized = TextNormalizer.normalize(query);
        if ("atlantis".equals(normalized)) {
            return world.getLocation("atlantlis");
        }
        return Optional.empty();
    }
}
