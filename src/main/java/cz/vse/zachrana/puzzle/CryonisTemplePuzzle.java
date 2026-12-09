package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

import java.util.List;

/**
 * Cryonis: golem Nix prozradí pořadí kamenných desek, jejich správné stisknutí otevře dveře.
 * Akce: mluv (nix), mackni/stiskni (deska). Rozpracované pořadí se neukládá.
 */
public class CryonisTemplePuzzle implements PlanetPuzzle {

    public static final String PLANET_ID = "cryonis";
    public static final String FLAG_HINT_GIVEN = "cryonis_hint_given";
    public static final String FLAG_DOOR_OPEN = "cryonis_door_open";

    private static final List<String> ORDER = List.of("mesic", "slunce", "hvezda", "kometa");

    // Pořadí desek (mesic, slunce, hvezda, kometa) je schované v hádance
    private static final String RIDDLE = "Kometa přeletí až úplně nakonec, po hvězdě. "
            + "Slunce vychází hned poté, co zhasne měsíc. "
            + "Hvězda se rozzáří teprve tehdy, když slunce zapadne.";

    private int progress = 0;

    @Override
    public String getPlanetId() {
        return PLANET_ID;
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_DOOR_OPEN);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Dveře jsou otevřené, Tepelný regulátor čeká uvnitř.";
        }
        if (!state.hasFlag(FLAG_HINT_GIVEN)) {
            return "Golem Nix u vchodu možná zná tajemství desek.";
        }
        return "Nix řekl: \"" + RIDDLE + "\" Desky nesou symboly hvězdy, komety, slunce a měsíce - "
                + "zkuste je stisknout tak, jak jdou za sebou.";
    }

    @Override
    public String handleAction(String action, String target, GameState state) {
        if (state.getStatus() != GameStatus.RUNNING) {
            return "Hra už skončila.";
        }
        if (!PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Tuto akci lze provést jen na planetě Cryonis.";
        }
        String a = TextNormalizer.normalize(action);
        String t = TextNormalizer.normalize(target);
        switch (a) {
            case "mluv":
                if (t.contains("nix") || t.contains("golem")) {
                    state.addFlag(FLAG_HINT_GIVEN);
                    return "Golem Nix zadunil: \"" + RIDDLE + "\" Desky na zdi nesou stejné symboly.";
                }
                return "S kým chcete mluvit? (nix)";
            case "mackni":
            case "stiskni":
                return press(t, state);
            default:
                return "Akci '" + a + "' tady nelze takto použít.";
        }
    }

    private String press(String target, GameState state) {
        if (isSolved(state)) {
            return "Dveře jsou už otevřené.";
        }
        String plate = ORDER.stream().filter(target::contains).findFirst().orElse(null);
        if (plate == null) {
            return "Která deska? (" + String.join(" / ", ORDER) + ")";
        }
        if (ORDER.get(progress).equals(plate)) {
            progress++;
            if (progress == ORDER.size()) {
                progress = 0;
                state.addFlag(FLAG_DOOR_OPEN);
                return "Poslední deska zapadla. Kamenné dveře se s duněním otevřely!";
            }
            return "Deska '" + plate + "' zapadla (" + progress + "/" + ORDER.size() + ").";
        }
        progress = 0;
        return "Deska '" + plate + "' se vrátila zpět a všechny ostatní se uvolnily. Začněte znovu.";
    }
}