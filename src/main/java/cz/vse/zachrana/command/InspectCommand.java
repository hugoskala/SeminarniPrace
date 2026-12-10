package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosShelterPuzzle;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class InspectCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public InspectCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "prozkoumat";
    }

    @Override
    public List<String> getAliases() {
        return List.of("prohledni", "prozkoumej", "rozhlidni", "rozhledni", "koukni");
    }

    @Override
    public String getDescription() {
        return "Prozkoumá aktuální lokalitu nebo konkrétní objekt, předmět či postavu.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String locationId = state.getCurrentLocationId();
        Optional<Location> locationOpt = world.getLocation(locationId);
        if (locationOpt.isEmpty()) {
            return "Neznámá lokalita.";
        }
        Location location = locationOpt.get();
        String target = CommandParser.joinArgs(args);

        Optional<AtlantisDivePuzzle> activeDive = getActiveAtlantisDive(locationId);
        if (activeDive.isPresent()) {
            String surfaceNote = activeDive.get().canSurface()
                    ? " (tady na začátku se ještě můžeš vrátit příkazem 'vyplav')"
                    : "";
            if (target.isEmpty()) {
                return "Jsi pod vodou v zatopeném trupu lodi Kormorán (kyslík: "
                        + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").\n"
                        + "Kolem tebe je jen temná voda a rozvětvená zatopená chodba — zvol směr 'vlevo' nebo 'vpravo'"
                        + surfaceNote + ".";
            }
            return "Pod vodou v zatopeném vraku teď nemůžeš nic zkoumat — zvol odbočku 'vlevo' nebo 'vpravo'"
                    + surfaceNote + ".";
        }

        Optional<BrrakisDesertPuzzle> activeCrossing = getActiveBrrakisCrossing(locationId);
        if (activeCrossing.isPresent()) {
            return activeCrossing.get().isShaking()
                    ? "Jsi uprostřed dun a ZEMĚ SE KLEPE — teď nic nezkoumej a okamžitě napiš 'stuj'!"
                    : "Jsi uprostřed otevřených dun a teď nemůžeš nic zkoumat — pokračuj písečnou chůzí příkazem 'krok'.";
        }

        if (target.isEmpty()) {
            return formatLocationOverview(world, location, state);
        }

        Optional<Item> invItem = state.getInventory().findByName(target);
        if (invItem.isPresent()) {
            return invItem.get().getName() + ": " + invItem.get().getDescription();
        }

        if (isPlanetSolved(locationId, state)) {
            return "Na planetě " + location.getName() + " už jsi dokončil vše potřebné — "
                    + "nic dalšího tu zkoumat nemusíš. Můžeš se vrátit na Lodní můstek ('let mustek').";
        }

        if (GameState.START_LOCATION_ID.equals(locationId) && state.isDriveRepaired()) {
            String normTarget = TextNormalizer.stripPreposition(target);
            if (normTarget.contains("pohon")) {
                return "Všechny čtyři moduly superpohonu jsou namontované a diagnostika hlásí zelenou. "
                        + "Loď je připravena opustit soustavu příkazem 'odlet'.";
            }
            if (normTarget.contains("paliv")) {
                return "V nádrži máš " + state.getFuel() + " jednotek paliva. "
                        + "Na závěrečný skok ze soustavy stačí 1 jednotka paliva ('odlet').";
            }
        }

        String puzzleResult = tryPuzzleInspect(locationId, target, state);
        if (puzzleResult != null) {
            return puzzleResult;
        }

        Optional<String> inspectable = location.inspectObject(target);
        if (inspectable.isPresent()) {
            return inspectable.get();
        }

        Optional<Item> roomItem = world.getAvailableItemsAt(locationId, state).stream()
                .filter(item -> item.matchesName(target))
                .findFirst();
        if (roomItem.isPresent()) {
            return roomItem.get().getName() + ": " + roomItem.get().getDescription();
        }

        Optional<Npc> npc = world.getNpcsAt(locationId).stream()
                .filter(n -> n.matchesName(target))
                .findFirst();
        if (npc.isPresent()) {
            return npc.get().getName() + ": " + npc.get().getDescription();
        }

        if (!location.getInspectables().isEmpty()) {
            String objects = String.join(", ", location.getInspectables().keySet());
            return "Nic takového tady nevidíš. Prozkoumat tu můžeš: " + objects + ".";
        }
        return "Nic takového tady nevidíš.";
    }

    private String tryPuzzleInspect(String locationId, String target, GameState state) {
        String norm = TextNormalizer.stripPreposition(target);
        if (AtlantisDivePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("prid") || norm.contains("lod") || norm.contains("schema"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", "pride", state))
                    .orElse(null);
        }
        if (AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("lekarnick") || norm.contains("medikit") || norm.contains("bedn")
                || norm.contains("skrink") || norm.contains("ampul") || norm.contains("lek")
                || norm.contains("manual") || norm.contains("rozprasovac"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
                    .orElse(null);
        }
        if (PyrosShelterPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("cidl") || norm.contains("senzor") || norm.contains("bour")
                || norm.contains("dver") || norm.contains("sejf") || norm.contains("kryt")
                || norm.contains("klavesnic") || norm.contains("displej") || norm.contains("zamek"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
                    .orElse(null);
        }
        if (BrrakisDesertPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("vrak") || norm.contains("tanker") || norm.contains("pisek") || norm.contains("poust"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
                    .orElse(null);
        }
        return null;
    }

    private Optional<AtlantisDivePuzzle> getActiveAtlantisDive(String locationId) {
        if (!AtlantisDivePuzzle.PLANET_ID.equals(locationId)) {
            return Optional.empty();
        }
        return puzzles.find(AtlantisDivePuzzle.PLANET_ID)
                .filter(AtlantisDivePuzzle.class::isInstance)
                .map(AtlantisDivePuzzle.class::cast)
                .filter(AtlantisDivePuzzle::isDiving);
    }

    private Optional<BrrakisDesertPuzzle> getActiveBrrakisCrossing(String locationId) {
        if (!BrrakisDesertPuzzle.PLANET_ID.equals(locationId)) {
            return Optional.empty();
        }
        return puzzles.find(BrrakisDesertPuzzle.PLANET_ID)
                .filter(BrrakisDesertPuzzle.class::isInstance)
                .map(BrrakisDesertPuzzle.class::cast)
                .filter(BrrakisDesertPuzzle::isCrossing);
    }

    // Vytvoří přehledný popis aktuální scény s postavami, objekty, předměty a doporučeným dalším krokem
    public static String formatLocationOverview(WorldDefinition world, Location location, GameState state) {
        String solvedOverview = buildSolvedPlanetOverview(location, state);
        if (solvedOverview != null) {
            return solvedOverview;
        }
        if (GameState.START_LOCATION_ID.equals(location.getId()) && state.isDriveRepaired()) {
            return "--- " + location.getName() + " ---\n"
                    + "Stojíš na můstku své opravené průzkumné lodě. Superpohon tiše hučí v pohotovostním režimu, "
                    + "diagnostika svítí zeleně a loď je připravena ke skoku ze soustavy ('odlet').\n"
                    + "Lze prozkoumat: " + String.join(", ", location.getInspectables().keySet());
        }

        StringBuilder sb = new StringBuilder();
        sb.append("--- ").append(location.getName()).append(" ---\n");
        sb.append(location.getDescription());

        String statusNote = buildLocationStatusNote(location.getId(), state);
        if (!statusNote.isEmpty()) {
            sb.append("\n").append(statusNote);
        }

        List<Npc> npcsHere = world.getNpcsAt(location.getId());
        if (!npcsHere.isEmpty()) {
            String npcNames = npcsHere.stream()
                    .map(Npc::getName)
                    .collect(Collectors.joining(", "));
            sb.append("\nPostavy: ").append(npcNames);
        }

        if (!location.getInspectables().isEmpty()) {
            String objects = String.join(", ", location.getInspectables().keySet());
            sb.append("\nLze prozkoumat: ").append(objects);
        }

        return sb.toString();
    }

    private static boolean isPlanetSolved(String locationId, GameState state) {
        return switch (locationId) {
            case AtlantisDivePuzzle.PLANET_ID -> state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED);
            case AmazonVirusPuzzle.PLANET_ID -> state.hasFlag(AmazonVirusPuzzle.FLAG_CURED);
            case PyrosShelterPuzzle.PLANET_ID -> state.hasFlag(PyrosShelterPuzzle.FLAG_SHELTER_OPEN);
            case CryonisTemplePuzzle.PLANET_ID -> state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN);
            case BrrakisDesertPuzzle.PLANET_ID -> state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED);
            default -> false;
        };
    }

    private static String buildSolvedPlanetOverview(Location location, GameState state) {
        String summary = switch (location.getId()) {
            case AtlantisDivePuzzle.PLANET_ID -> state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)
                    ? "Ponor do zatopené strojovny Kormoránu už máš úspěšně za sebou a Kvantový kondenzátor máš u sebe."
                    : null;
            case AmazonVirusPuzzle.PLANET_ID -> state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                    ? "Nákaza ustoupila, Termoizolační plášť máš u sebe a stráže tě volně pouští zpět k lodi."
                    : null;
            case PyrosShelterPuzzle.PLANET_ID -> state.hasFlag(PyrosShelterPuzzle.FLAG_SHELTER_OPEN)
                    ? "Pancéřové dveře krytu jsou dokořán, Jarmila je v bezpečí, vybavení máš u sebe a palivo je v nádrži."
                    : null;
            case CryonisTemplePuzzle.PLANET_ID -> state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)
                    ? "Kamenné dveře vnitřní svatyně jsou otevřené a Tepelný regulátor máš u sebe."
                    : null;
            case BrrakisDesertPuzzle.PLANET_ID -> state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)
                    ? "Dorazil jsi k rozlomenému tankeru, Fázový stabilizátor máš u sebe a palivo je v nádrži."
                    : null;
            default -> null;
        };
        if (summary == null) {
            return null;
        }
        return "--- " + location.getName() + " [dokončeno] ---\n"
                + summary + "\n"
                + "Na této planetě už jsi dokončil vše potřebné — můžeš se vrátit na Lodní můstek ('let mustek').";
    }

    private static String buildLocationStatusNote(String locationId, GameState state) {
        switch (locationId) {
            case GameState.START_LOCATION_ID:
                if (state.isDriveRepaired()) {
                    return "Superpohon hučí v pohotovostním režimu - loď je připravena ke skoku ze soustavy!";
                }
                long parts = state.getInventory().countDriveParts();
                if (parts >= GameState.REQUIRED_DRIVE_PARTS) {
                    return "Máš u sebe všechny 4 součástky superpohonu - můžeš se pustit do opravy!";
                }
                if (parts > 0) {
                    return "Na opravu superpohonu už máš " + parts + "/" + GameState.REQUIRED_DRIVE_PARTS + " součástek.";
                }
                return "";
            case AtlantisDivePuzzle.PLANET_ID:
                return state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)
                        ? "Ponor do zatopené strojovny Kormoránu už máš úspěšně za sebou."
                        : "";
            case AmazonVirusPuzzle.PLANET_ID:
                if (state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
                    return "Nákaza ustoupila a stráže tě volně pouští zpět k lodi.";
                }
                return state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                        ? "Stráže hlídají palisádu a k lodi tě nepustí, dokud nevyléčíš kmen i sebe."
                        : "";
            case PyrosShelterPuzzle.PLANET_ID:
                return state.hasFlag(PyrosShelterPuzzle.FLAG_SHELTER_OPEN)
                        ? "Pancéřové dveře krytu jsou dokořán a Jarmila je v bezpečí."
                        : "Pancéřové dveře krytu jsou zablokované nouzovým resetem (3 pokusy na zadání kódu).";
            case CryonisTemplePuzzle.PLANET_ID:
                return state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)
                        ? "Kamenné dveře vnitřní svatyně jsou otevřené."
                        : "";
            case BrrakisDesertPuzzle.PLANET_ID:
                return state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)
                        ? "Stojíš přímo u otevřeného trupu zříceného tankeru."
                        : "";
            default:
                return "";
        }
    }
}
