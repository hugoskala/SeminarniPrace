package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class FlyCommand implements Command {

    private static final String LEAVE_WARN_PREFIX = "warn_leave_";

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
        String rawQuery = CommandParser.joinArgs(args);
        String currentId = state.getCurrentLocationId();

        if (rawQuery.isEmpty()) {
            if (!GameState.START_LOCATION_ID.equals(currentId)) {
                return "Z planety se můžeš vrátit pouze na loď: napiš 'let mustek'.";
            }
            boolean hasProtection = state.getInventory().hasProtection();
            String accessible = world.getPlanets().stream()
                    .filter(p -> !p.isRequiresProtection() || hasProtection)
                    .map(Location::getName)
                    .collect(Collectors.joining(", "));
            return "Kam chceš letět? Dostupné planety: " + accessible + " (např. 'let atlantis').";
        }

        boolean forceLeave = rawQuery.endsWith(" potvrdit") || rawQuery.endsWith(" hned");
        String targetQuery = forceLeave
                ? rawQuery.replaceFirst("\\s+(potvrdit|hned)$", "").trim()
                : rawQuery;

        Optional<Location> targetOpt = world.findLocationByName(targetQuery);
        if (targetOpt.isEmpty()) {
            return "Neznámý cíl letu '" + targetQuery + "'. Zadej 'mapa' pro přehled planet (nebo 'let mustek' pro návrat na loď).";
        }

        Location target = targetOpt.get();
        if (currentId.equals(target.getId())) {
            return "Už se nacházíš v lokalitě " + target.getName() + ".";
        }

        if (GameState.START_LOCATION_ID.equals(target.getId())) {
            return flyBackToBridge(currentId, target, forceLeave, state);
        }

        if (!GameState.START_LOCATION_ID.equals(currentId)) {
            return "Přímý přelet mezi planetami není možný. Nejdřív se vrať na Lodní můstek ('let mustek').";
        }

        if (target.isRequiresProtection() && !state.getInventory().hasProtection()) {
            return "Na planetu " + target.getName() + " nemůžeš přistát bez Termoizolačního pláště - "
                    + "extrémní teploty na povrchu by tě okamžitě zabily. (Ochrannou výbavu hledej na planetě Amazon.)";
        }

        if (!target.getInitialItemIds().isEmpty() && world.getAvailableItemsAt(target.getId(), state).isEmpty()) {
            return "Na planetě " + target.getName() + " už jsi všechno potřebné získal. "
                    + "Další let tam by zbytečně spotřeboval palivo potřebné na zbytek výpravy.";
        }

        List<Item> fuelItems = state.getInventory().getByType(ItemType.FUEL);
        if (state.getFuel() < 1 && fuelItems.isEmpty()) {
            return "Nemáš dostatek paliva k letu na planetu " + target.getName() + ".";
        }

        String lowFuelWarning = checkSuicidalLastFuelJump(target, state);
        if (lowFuelWarning != null) {
            return lowFuelWarning;
        }

        StringBuilder response = new StringBuilder();
        if (state.getFuel() < 1) {
            Item canister = fuelItems.get(0);
            int added = Math.max(1, canister.getFuelAmount());
            state.addFuel(added);
            state.getInventory().removeItem(canister.getId());
            state.markItemConsumed(canister.getId());
            response.append("Před startem přeléváš ").append(canister.getName())
                    .append(" z inventáře do nádrže (+").append(added).append(" palivo).\n");
        }

        state.consumeFuel(1);
        state.setCurrentLocationId(target.getId());
        state.setOxygen(GameState.MAX_OXYGEN);

        response.append("Přelétáš na planetu ").append(target.getName())
                .append(" (-1 palivo, v nádrži zbývá: ").append(state.getFuel()).append(").\n\n");

        String captureEvent = "";
        if (AmazonVirusPuzzle.PLANET_ID.equals(target.getId())
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)) {
            Optional<PlanetPuzzle> amazonPuzzle = puzzles.find(AmazonVirusPuzzle.PLANET_ID);
            if (amazonPuzzle.isPresent()) {
                captureEvent = amazonPuzzle.get().handleAction("pristani", "", state) + "\n\n";
            }
        }

        response.append(captureEvent);
        response.append(InspectCommand.formatLocationOverview(world, target, state));
        return response.toString();
    }

    private String flyBackToBridge(String currentId, Location bridge, boolean forceLeave, GameState state) {
        if (AmazonVirusPuzzle.PLANET_ID.equals(currentId)
                && state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
            return "Stráže Amazonek ti blokují cestu k lodi - a bez léku bys navíc sám nepřežil. Nejdřív vyléč sebe i osadu pomocí lékárničky.";
        }

        if (AtlantisDivePuzzle.PLANET_ID.equals(currentId)) {
            Optional<AtlantisDivePuzzle> diveOpt = puzzles.find(AtlantisDivePuzzle.PLANET_ID)
                    .filter(AtlantisDivePuzzle.class::isInstance)
                    .map(AtlantisDivePuzzle.class::cast);
            if (diveOpt.isPresent() && diveOpt.get().isDiving()) {
                if (diveOpt.get().canSurface()) {
                    return "Jsi pod vodou u vstupu do vraku — k lodi se musíš nejdřív vrátit na hladinu ('vyplav').";
                }
                return "Jsi hluboko v zatopeném vraku a k lodi se odsud nedostaneš — musíš proplavat dál ('vlevo' nebo 'vpravo').";
            }
        }

        List<Item> remainingEssential = world.getAvailableItemsAt(currentId, state).stream()
                .filter(FlyCommand::isEssentialItem)
                .toList();

        String warnFlag = LEAVE_WARN_PREFIX + currentId;
        if (!forceLeave && !remainingEssential.isEmpty() && !state.hasFlag(warnFlag)) {
            state.addFlag(warnFlag);
            return "Varování palubního počítače: Zásoby paliva jsou velmi těsné. Pokud z planety odletíš bez místní součástky, "
                    + "další let sem tě bude stát další palivo a nemusí ti zbýt na únik ze soustavy.\n"
                    + "(Jestli chceš přesto odletět, zadej 'let mustek' ještě jednou.)";
        }
        state.removeFlag(warnFlag);

        state.setCurrentLocationId(GameState.START_LOCATION_ID);
        state.setOxygen(GameState.MAX_OXYGEN);
        int invFuel = state.getInventory().getByType(ItemType.FUEL).stream()
                .mapToInt(item -> Math.max(1, item.getFuelAmount()))
                .sum();
        String fuelNote = invFuel > 0
                ? state.getFuel() + " (+" + invFuel + " v inventáři)"
                : String.valueOf(state.getFuel());
        return "Vrátil ses zpět na " + bridge.getName() + " (palivo v nádrži: " + fuelNote + ").\n\n"
                + InspectCommand.formatLocationOverview(world, bridge, state);
    }

    // Zabrání nechtěnému softlocku, kdy má hráč poslední 1 palivo a letěl by na planetu bez paliva, ačkoliv jinde palivo je
    private String checkSuicidalLastFuelJump(Location target, GameState state) {
        int reserveFuel = state.getInventory().getByType(ItemType.FUEL).stream()
                .mapToInt(item -> Math.max(1, item.getFuelAmount()))
                .sum();
        if (state.getFuel() + reserveFuel > 1) {
            return null;
        }
        if (planetHasAvailableFuel(target.getId(), state)) {
            return null;
        }
        boolean hasProtection = state.getInventory().hasProtection();
        List<String> fuelPlanets = world.getPlanets().stream()
                .filter(planet -> !planet.getId().equals(target.getId()))
                .filter(planet -> !planet.isRequiresProtection() || hasProtection)
                .filter(planet -> planetHasAvailableFuel(planet.getId(), state))
                .map(Location::getName)
                .toList();
        if (fuelPlanets.isEmpty()) {
            return null;
        }
        return "Varování navigace: V nádrži máš poslední 1 jednotku paliva a na planetě " + target.getName()
                + " skenery nedetekují žádné palivo - po přistání bys v soustavě navždy uvízl.\n"
                + "Nejdřív doplň zásoby na planetě s palivem: " + String.join(", ", fuelPlanets) + ".";
    }

    private boolean planetHasAvailableFuel(String locationId, GameState state) {
        return world.getAvailableItemsAt(locationId, state).stream()
                .anyMatch(item -> item.getType() == ItemType.FUEL);
    }

    private static boolean isEssentialItem(Item item) {
        return item.getType() == ItemType.DRIVE_PART
                || item.getType() == ItemType.FUEL
                || item.getType() == ItemType.PROTECTION;
    }
}
