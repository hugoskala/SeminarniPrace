package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Brrakis: Spargar naučí písečnou chůzi, bez ní přechod pouště znamená smrt od červů.
 * Akce: mluv (spargar), prohledni, prejdi/jdi (pisek/poust/vrak).
 */
public class BrrakisDesertPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "brrakis";
    public static final String FLAG_WRECK_REACHED = "brrakis_wreck_reached";

    public BrrakisDesertPuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_WRECK_REACHED);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Jsi přímo u vraku tankeru - seber vybavení ('vezmi vse') a vrať se na loď ('let mustek').";
        }
        if (!state.isHasSandwalk()) {
            return "Pod pískem loví pouštní červi. Nejdřív si promluv se Spargarem na skalách ('mluv spargar').";
        }
        return "Ovládáš písečnou chůzi - vyraz přes duny k vraku tankeru příkazem 'jdi vrak'.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "spargar", "domorod", "poutnik")) {
                    if (isSolved(state)) {
                        return "Domorodec Spargar: Písečnou chůzi už máš v krvi. Posluž si v troskách tankeru, "
                                + "mrtvým už to palivo ani stabilizátor nepomůžou.";
                    }
                    state.setHasSandwalk(true);
                    return "Domorodec Spargar: Viděl jsem ten váš tanker padat z nebe. Přeživší se rozběhli přes duny ke skalám, "
                            + "jenže pravidelný dusot bot přivolá červy během pár vteřin.\n"
                            + "Spargar ti na kraji písku ukazuje lámavý, klouzavý krok bez pravidelného rytmu - naučil ses písečnou chůzi!\n"
                            + "Teď už můžeš bezpečně přejít duny k tankeru příkazem 'jdi vrak' (nebo 'jdi pisek').";
                }
                return "S kým chceš mluvit? Na skalách stojí Domorodec Spargar ('mluv spargar').";
            case "prohledni":
                if (matches(target, "vrak", "tanker")) {
                    if (isSolved(state)) {
                        return "Stojíš u rozlomeného trupu mezihvězdného tankeru. Nákladový prostor se stabilizátorem a palivem je otevřený.";
                    }
                    return "Za dunami leží rozlomený trup mezihvězdného tankeru staré výpravy. Skener v něm hlásí Fázový stabilizátor "
                            + "a dvě neporušené buňky paliva, ale dělí tě od něj otevřený písek.";
                }
                return "Písek mezi skalami a tankerem se občas zachvěje, jako by pod ním plavalo něco obrovského. "
                        + (state.isHasSandwalk()
                        ? "S písečnou chůzí od Spargara už přes něj můžeš bezpečně přejít ('jdi vrak')."
                        : "Vkročit tam běžným krokem by znamenalo jistou smrt - nejdřív si promluv se Spargarem ('mluv spargar').");
            case "prejdi":
            case "jdi":
                return cross(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String cross(String target, GameState state) {
        if (!matches(target, "pisek", "pisk", "poust", "duny", "vrak", "tanker")) {
            return "Kam chceš vyrazit? Za dunami leží tanker - napiš 'jdi vrak' nebo 'jdi pisek'.";
        }
        if (isSolved(state)) {
            return "Už stojíš přímo u vraku tankeru.";
        }
        if (!state.isHasSandwalk()) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Vkročil jsi na otevřený písek běžným pravidelným krokem. Duny kolem tebe se okamžitě propadly "
                    + "a obří pouštní červ tě stáhl do hlubin.";
        }
        state.addFlag(FLAG_WRECK_REACHED);
        return "Nepravidelným klouzavým krokem písečné chůze jsi překonal otevřené duny. Otřesy pod pískem tě minuly "
                + "a bezpečně jsi dorazil k rozlomenému tankeru!\n"
                + "V útrobách vraku leží Fázový stabilizátor a dvě nádrže paliva - seber je příkazem 'vezmi vse' "
                + "(nebo jednotlivě 'vezmi stabilizator', 'vezmi palivo').";
    }
}
