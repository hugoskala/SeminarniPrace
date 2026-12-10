package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

import java.util.List;
import java.util.Map;

/**
 * Cryonis: golem Nix prozradí pořadí kamenných desek, jejich správné stisknutí otevře dveře.
 * Akce: mluv (nix), mackni/stiskni (deska). Rozpracované pořadí se neukládá.
 */
public class CryonisTemplePuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "cryonis";
    public static final String FLAG_HINT_GIVEN = "cryonis_hint_given";
    public static final String FLAG_DOOR_OPEN = "cryonis_door_open";

    private static final List<String> ORDER = List.of("mesic", "slunce", "hvezda", "kometa");
    private static final Map<String, String> PLATE_STEMS = Map.of(
            "mesic", "mesic",
            "slunce", "slunc",
            "hvezda", "hvezd",
            "kometa", "komet"
    );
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

    public CryonisTemplePuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_DOOR_OPEN);
    }

    @Override
    public void resetRuntimeState() {
        progress = 0;
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            if (!state.isItemCollected("tepelny_regulator")) {
                return "Dveře svatyně jsou otevřené - Tepelný regulátor se po nalezení automaticky přidá do inventáře.";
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
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "nix", "golem")) {
                    if (isSolved(state)) {
                        return "Kamenný golem Nix: Nebeský řád byl naplněn. Tepelný regulátor ze svatyně ti právem náleží "
                                + "— ať tě bezpečně dovede domů.";
                    }
                    state.addFlag(FLAG_HINT_GIVEN);
                    return "Kamenný golem Nix pomalu pozvedl hlavu a zaduněl:\n\"" + RIDDLE + "\"\n"
                            + "Na stěně vedle dveří jsou zasazené čtyři pohyblivé kamenné desky - měsíc, slunce, hvězda a kometa ('stiskni <deska>').";
                }
                return "S kým chceš mluvit? (nix)";
            case "mackni":
            case "stiskni":
                return press(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String press(String target, GameState state) {
        if (isSolved(state)) {
            return "Kamenné dveře svatyně už jsou dokořán.";
        }
        String plate = ORDER.stream()
                .filter(key -> target.contains(PLATE_STEMS.getOrDefault(key, key)))
                .findFirst()
                .orElse(null);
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
                        + "Na podstavci uvnitř spočívá Tepelný regulátor, který se automaticky přidal do inventáře.";
            }
            return "Deska '" + label + "' s cvaknutím zapadla do stěny (" + progress + "/" + ORDER.size() + ").";
        }
        progress = 0;
        return "Deska '" + label + "' narazila na odpor a všechny dosud zatlačené kameny vystřelily zpět do výchozí polohy. "
                + "Musíš začít od první desky znovu.";
    }
}
