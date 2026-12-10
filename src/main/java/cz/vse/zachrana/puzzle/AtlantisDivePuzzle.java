package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Atlantis: prohlédnutí přídě odhalí trasu, ponor je série voleb vlevo/vpravo.
 * Akce: prozkoumat (pride), ponor, vlevo, vpravo (i jako jdi/plav + směr), vyplav.
 * Průběh ponoru se nikam neukládá - po načtení hry se ponor začíná znovu.
 */
public class AtlantisDivePuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "atlantis";
    public static final String FLAG_SCHEMA_READ = "atlantis_schema_read";
    public static final String FLAG_SOLVED = "atlantis_solved";

    // Skutečná trasa pod vodou: L = vlevo, P = vpravo (vrak leží převrácený kýlem vzhůru, takže na schématu z přídě jsou směry zrcadlově obrácené)
    private static final String ROUTE = "LPPLP";

    private static final String[] SECTION_DESCRIPTIONS = {
            "Proplaval jsi zatopenou přechodovou komorou, kde nad hlavou visí převrácené podlahové rošty",
            "Minul jsi zborcenou přepážku a pokračuješ podél potrubí chlazení",
            "Protáhl ses kolem kajut posádky až k servisní šachtě",
            "Proplul jsi šachtou přímo před poklop hlavní strojovny"
    };

    private boolean diving = false;
    private boolean committed = false;
    private int step = 0;

    public AtlantisDivePuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_SOLVED);
    }

    public boolean isDiving() {
        return diving;
    }

    public boolean canSurface() {
        return diving && !committed && step == 0;
    }

    @Override
    public void resetRuntimeState() {
        diving = false;
        committed = false;
        step = 0;
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Kvantový kondenzátor už máš u sebe, na Atlantis tu nic dalšího nezbývá.";
        }
        if (!state.hasFlag(FLAG_SCHEMA_READ)) {
            return "Než se ponoříš, prohlédni vyčnívající příď vraku - je na ní schéma chodeb.";
        }
        return "Původní schéma z přídě: " + describeBlueprintRoute()
                + ". Pozor: vrak Kormoránu leží pod vodou převrácený kýlem vzhůru, takže vlevo a vpravo ze schématu jsou pod vodou zrcadlově obrácené! "
                + "Při 0/" + GameState.MAX_OXYGEN + " kyslíku se utopíš (vyplavat jde jen na samém začátku ponoru).";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (isSolved(state)) {
            if ("prozkoumat".equals(action) || "prohledni".equals(action)) {
                return "Zatopenou strojovnu Kormoránu už jsi prohledal a Kvantový kondenzátor máš u sebe.";
            }
            return "Ponor do strojovny už máš úspěšně za sebou.";
        }
        switch (action) {
            case "prozkoumat":
            case "prohledni":
                return inspect(target, state);
            case "ponor":
                if (diving) {
                    String surfaceHint = (!committed && step == 0) ? " (případně 'vyplav')" : "";
                    return "Už jsi pod vodou (kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN
                            + "). Zvol odbočku 'vlevo' nebo 'vpravo'" + surfaceHint + ".";
                }
                diving = true;
                committed = false;
                step = 0;
                state.setOxygen(GameState.MAX_OXYGEN);
                StringBuilder diveMsg = new StringBuilder();
                diveMsg.append("Zapnul jsi nouzovou kyslíkovou bombu a ponořil ses ke vstupu do zatopeného trupu\n")
                        .append("lodi Kormorán (kyslík: ").append(state.getOxygen()).append("/").append(GameState.MAX_OXYGEN).append(").\n\n")
                        .append("Je ti úplně jasné, že ponor je nebezpečný — zatopený trup může být hotové bludiště\n")
                        .append("plné slepých uliček a s tak malou zásobou kyslíku nemáš moc šancí udělat chybu.\n")
                        .append("Jakmile vpluješ hlouběji do vraku, zpět na hladinu už vyplavat nestihneš.\n");
                if (!state.hasFlag(FLAG_SCHEMA_READ)) {
                    diveMsg.append("\nVAROVÁNÍ: Neznáš ani část trasy — vydat se dovnitř naslepo bez prohlédnutí přídě\n")
                            .append("je extrémně nebezpečné! Tady u vstupu se ještě můžeš vrátit. ('vyplav')\n");
                } else {
                    diveMsg.append("Tady na začátku můžeš ponor ještě přerušit. ('vyplav')\n");
                }
                diveMsg.append("\nPřed tebou se chodba větví - vyber směr 'vlevo' nebo 'vpravo'.");
                return diveMsg.toString();
            case "vyplav":
                if (!diving) {
                    return "Nejsi pod vodou, stojíš u hladiny vedle přídě vraku.";
                }
                if (committed || step > 0) {
                    return "Jsi už příliš hluboko v zatopeném vraku – zpět na hladinu se vrátit nestihneš. Musíš pokračovat dál ('vlevo' nebo 'vpravo').";
                }
                diving = false;
                committed = false;
                step = 0;
                return "Vyplaval jsi zpět na hladinu k vyčnívající přídi vraku.";
            case "zpet":
            case "predchozi":
                return moveBack(state);
            case "zacatek":
            case "restart":
                return returnToStart(state);
            case "vlevo":
            case "doleva":
                return choose('L', state);
            case "vpravo":
            case "doprava":
                return choose('P', state);
            case "jdi":
            case "plav":
                if (target.equals("vlevo") || target.equals("doleva")) {
                    return choose('L', state);
                }
                if (target.equals("vpravo") || target.equals("doprava")) {
                    return choose('P', state);
                }
                if (target.equals("zpet") || target.equals("predchozi")) {
                    return moveBack(state);
                }
                if (target.equals("zacatek") || target.equals("start")) {
                    return returnToStart(state);
                }
                return diving
                        ? "Pod vodou můžeš zvolit 'vlevo', 'vpravo', 'zpet' nebo 'zacatek'" + ((!committed && step == 0) ? " (případně 'vyplav')." : ".")
                        : "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
            default:
                return unknownAction(action);
        }
    }

    private String moveBack(GameState state) {
        if (!diving) {
            return "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
        }
        if (step == 0) {
            return "Jsi už na začátku ponoru; můžeš pokračovat vlevo/vpravo nebo vyplavat.";
        }
        step--;
        return "Vrátil ses o jeden úsek zpět. Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ".";
    }

    private String returnToStart(GameState state) {
        if (!diving) {
            return "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
        }
        if (step == 0) {
            return "Jsi už na začátku ponoru.";
        }
        step = 0;
        return "Vrátil ses na začátek ponoru. Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ".";
    }

    private String inspect(String target, GameState state) {
        if (matches(target, "prid", "lod", "vrak", "schema")) {
            state.addFlag(FLAG_SCHEMA_READ);
            return "Na rezavém plášti převrácené přídě lodi Kormorán je vzhůru nohama vyryté původní nouzové schéma "
                    + "chodeb ke strojovně:\n"
                    + describeBlueprintRoute() + ".";
        }
        return "Nic zajímavého jsi nenašel.";
    }

    private String choose(char direction, GameState state) {
        if (!diving) {
            return "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
        }
        committed = true;
        if (ROUTE.charAt(step) == direction) {
            String desc = SECTION_DESCRIPTIONS[Math.min(step, SECTION_DESCRIPTIONS.length - 1)];
            step++;
            if (step == ROUTE.length()) {
                diving = false;
                committed = false;
                state.addFlag(FLAG_SOLVED);
                return "Vplul jsi do zatopené strojovny Kormoránu! V nouzovém lůžku jsi našel neporušený Kvantový kondenzátor, "
                        + "uvolnil ho a vyplaval s ním zpět na hladinu (přidán do inventáře).";
            }
            return desc + " (úsek " + step + "/" + ROUTE.length() + "). Před tebou se chodba znovu větví - pokračuj 'vlevo' nebo 'vpravo'.";
        }
        int oxygen = Math.max(0, state.getOxygen() - 1);
        state.setOxygen(oxygen);
        if (oxygen == 0) {
            diving = false;
            committed = false;
            step = 0;
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Slepá zatopená chodba! Došel ti kyslík v nouzové bombě (0/" + GameState.MAX_OXYGEN
                    + ") a v zatopeném vraku ses utopil.";
        }
        return "Slepá zatopená chodba! Nouzová cedule na přepážce nad tebou visí vzhůru nohama. "
                + "Ztratil jsi jeden dílek kyslíku a vrátil ses na poslední rozcestí, kde můžeš zvolit druhou odbočku. Kyslík: "
                + oxygen + "/" + GameState.MAX_OXYGEN + ".";
    }

    // Vrací původní schéma lodi (zrcadlově obrácené oproti převrácenému vraku pod vodou)
    private static String describeBlueprintRoute() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROUTE.length(); i++) {
            if (sb.length() > 0) {
                sb.append(" -> ");
            }
            sb.append(ROUTE.charAt(i) == 'L' ? "vpravo" : "vlevo");
        }
        return sb.toString();
    }
}
