package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

import java.util.List;
import java.util.Map;

/**
 * Cryonis: golem Nix prozradí pořadí kamenných desek, jejich správné stisknutí otevře dveře.
 * Akce: mluv (nix), mackni/stiskni (deska). Rozpracované pořadí se neukládá.
 */
public class CryonisTemplePuzzle implements PlanetPuzzle {

    public static final String PLANET_ID = "cryonis";
    public static final String FLAG_HINT_GIVEN = "cryonis_hint_given";
    public static final String FLAG_DOOR_OPEN = "cryonis_door_open";

    private static final List<String> ORDER = List.of("mesic", "slunce", "hvezda", "kometa");
    private static final Map<String, String> PLATE_LABELS = Map.of(
            "mesic", "Měsíc",
            "slunce", "Slunce",
            "hvezda", "Hvězda",
            "kometa", "Kometa"
    );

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
            if (!state.isItemCollected("tepelny_regulator")) {
                return "Dveře svatyně jsou otevřené - vezmi Tepelný regulátor příkazem 'vezmi regulator'.";
            }
            return "Tepelný regulátor už máš, můžeš se vrátit na loď ('let mustek').";
        }
        if (!state.hasFlag(FLAG_HINT_GIVEN)) {
            return "Promluv s kamenným golemem Nixem ('mluv nix'), zná správné pořadí čtyř desek.";
        }
        return "Nixova hádanka: \"" + RIDDLE + "\" Postupně desky zatlač příkazem 'stiskni <deska>' "
                + "(mesic / slunce / hvezda / kometa).";
    }

    @Override
    public String handleAction(String action, String target, GameState state) {
        if (state.getStatus() != GameStatus.RUNNING) {
            return "Hra už skončila.";
        }
        if (!PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Tuto akci můžeš provést jen na planetě Cryonis.";
        }
        String a = TextNormalizer.normalize(action);
        String t = TextNormalizer.stripPreposition(target);
        switch (a) {
            case "mluv":
                if (t.contains("nix") || t.contains("golem")) {
                    if (isSolved(state)) {
                        return "Kamenný golem Nix: Nebeský řád byl naplněn. Vstoupit do komnaty a vzít si Tepelný regulátor "
                                + "je ti dovoleno.";
                    }
                    state.addFlag(FLAG_HINT_GIVEN);
                    return "Kamenný golem Nix pomalu pozvedl hlavu a zaduněl:\n\"" + RIDDLE + "\"\n"
                            + "Na stěně vedle dveří vidíš čtyři kamenné desky: měsíc, slunce, hvězda a kometa "
                            + "(zatlač je postupně příkazem 'stiskni <deska>', např. 'stiskni mesic').";
                }
                return "S kým chceš mluvit? Stojí tu jen Kamenný golem Nix ('mluv nix').";
            case "mackni":
            case "stiskni":
                return press(t, state);
            default:
                return "Akci '" + a + "' tady takto použít nejde.";
        }
    }

    private String press(String target, GameState state) {
        if (isSolved(state)) {
            return "Kamenné dveře svatyně už jsou dokořán.";
        }
        String plate = ORDER.stream().filter(target::contains).findFirst().orElse(null);
        if (plate == null) {
            return "Kterou desku chceš stisknout? Na zdi jsou: měsíc, slunce, hvězda, kometa (např. 'stiskni mesic').";
        }
        String label = PLATE_LABELS.getOrDefault(plate, plate);
        if (ORDER.get(progress).equals(plate)) {
            progress++;
            if (progress == ORDER.size()) {
                progress = 0;
                state.addFlag(FLAG_DOOR_OPEN);
                return "Čtvrtá deska (" + label + ") zapadla do zdi. Ozvalo se hluboké zadunění, gravitační zámek povolil "
                        + "a kamenné dveře svatyně se otevřely!\n"
                        + "Na podstavci uvnitř spočívá Tepelný regulátor - seber ho příkazem 'vezmi regulator'.";
            }
            return "Deska '" + label + "' s cvaknutím zapadla do stěny (" + progress + "/" + ORDER.size() + ").";
        }
        progress = 0;
        return "Deska '" + label + "' narazila na odpor a všechny dosud zatlačené kameny vystřelily zpět do výchozí polohy. "
                + "Musíš začít od první desky znovu.";
    }
}
