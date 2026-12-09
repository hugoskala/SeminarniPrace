package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/** Společný základ hádanek: kontrola běžící hry a polohy hráče, normalizace vstupu. */
public abstract class AbstractPlanetPuzzle implements PlanetPuzzle {

    private final String planetId;

    protected AbstractPlanetPuzzle(String planetId) {
        this.planetId = planetId;
    }

    @Override
    public String getPlanetId() {
        return planetId;
    }

    @Override
    public final String handleAction(String action, String target, GameState state) {
        if (state.getStatus() != GameStatus.RUNNING) {
            return "Hra už skončila.";
        }
        if (!planetId.equals(state.getCurrentLocationId())) {
            return "Tuto akci můžeš provést jen na planetě " + planetId + ".";
        }
        return process(TextNormalizer.normalize(action), TextNormalizer.stripPreposition(target), state);
    }

    // action a target jsou už normalizované (bez diakritiky, malá písmena)
    protected abstract String process(String action, String target, GameState state);

    // True, pokud cíl obsahuje některý z vyhledávaných názvů
    protected static boolean matches(String target, String... names) {
        for (String name : names) {
            if (target.contains(name)) {
                return true;
            }
        }
        return false;
    }

    protected static String unknownAction(String action) {
        return "Akci '" + action + "' tady takto použít nejde.";
    }
}
