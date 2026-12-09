package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

/**
 * Atlantis: prohlédnutí přídě odhalí trasu, ponor je série voleb vlevo/vpravo.
 * Akce: prozkoumat (pride), ponor, vlevo, vpravo (i jako jdi/plav + směr), vyplav.
 * Průběh ponoru se nikam neukládá - po načtení hry se ponor začíná znovu.
 */
public class AtlantisDivePuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "atlantis";
    public static final String FLAG_SCHEMA_READ = "atlantis_schema_read";
    public static final String FLAG_SOLVED = "atlantis_solved";

    // L = vlevo, P = vpravo
    private static final String ROUTE = "LPPLP";

    private static final String[] SECTION_DESCRIPTIONS = {
            "Proplaval jsi zatopenou přechodovou komorou k nákladovému prostoru",
            "Minul jsi zborcenou přepážku a pokračuješ podél potrubí chlazení",
            "Protáhl ses kolem kajut posádky až k servisní šachtě",
            "Proplul jsi šachtou přímo před poklop hlavní strojovny"
    };

    private boolean diving = false;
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

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Kvantový kondenzátor už máš u sebe, na Atlantis tu nic dalšího nezbývá.";
        }
        if (!state.hasFlag(FLAG_SCHEMA_READ)) {
            return "Než se ponoříš, prohlédni vyčnívající příď vraku - je na ní schéma chodeb.";
        }
        return "Čitelná část schématu: " + describePartialRoute()
                + ". Nečitelné odbočky musíš vyzkoušet pod vodou. Když zvolíš slepou chodbu, ztratíš 1 dílek kyslíku a vrátíš se na předchozí rozcestí, kde můžeš zkusit druhou odbočku.";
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
                diving = true;
                step = 0;
                return "Zadržel jsi dech a ponořil ses do zatopeného trupu lodi Kormorán (kyslík: "
                        + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").\n"
                        + "Před tebou se chodba dělí na dvě větve: vlevo a vpravo.";
            case "vyplav":
                if (!diving) {
                    return "Nejsi pod vodou, stojíš u hladiny vedle přídě vraku.";
                }
                diving = false;
                step = 0;
                return "Vyplaval jsi zpět na hladinu a zhluboka se nadechl (zbývající zásoba kyslíku: "
                        + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").";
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
                        ? "Pod vodou můžeš zvolit 'vlevo', 'vpravo', 'zpet' nebo 'zacatek' (případně 'vyplav')."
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
        return spendOxygenAndDescribe(state, "Vrátil ses na začátek ponoru");
    }

    private String spendOxygenAndDescribe(GameState state, String action) {
        int oxygen = Math.max(0, state.getOxygen() - 1);
        if (oxygen == 0) {
            step = 0;
            diving = false;
            state.setOxygen(GameState.MAX_OXYGEN);
            return action + ". Došla zásoba kyslíku, takže ses vrátil na hladinu a ponor musíš začít znovu. Přístroj byl doplněn (kyslík: "
                    + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").";
        }
        state.setOxygen(oxygen);
        return action + " a spotřeboval jsi jeden dílek kyslíku (zbývá " + oxygen + "/" + GameState.MAX_OXYGEN + ").";
    }

    private String inspect(String target, GameState state) {
        if (matches(target, "prid", "lod", "vrak", "schema")) {
            state.addFlag(FLAG_SCHEMA_READ);
            return "Na rezavém plášti přídě lodi Kormorán je vyryté nouzové schéma zatopených chodeb ke strojovně. "
                    + "Část rytiny ale rozežrala koroze, takže čitelné zůstaly jen některé odbočky:\n"
                    + describePartialRoute() + ".";
        }
        return "Nic zajímavého jsi nenašel.";
    }

    private String choose(char direction, GameState state) {
        if (!diving) {
            return "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
        }
        if (ROUTE.charAt(step) == direction) {
            String desc = SECTION_DESCRIPTIONS[Math.min(step, SECTION_DESCRIPTIONS.length - 1)];
            step++;
            if (step == ROUTE.length()) {
                diving = false;
                state.addFlag(FLAG_SOLVED);
                return "Vplul jsi do zatopené strojovny Kormoránu! V nouzovém lůžku jsi našel neporušený Kvantový kondenzátor, "
                        + "uvolnil ho a vyplaval s ním zpět na hladinu (přidán do inventáře).";
            }
            return desc + " (úsek " + step + "/" + ROUTE.length() + "). Před tebou jsou další dvě odbočky: vlevo a vpravo.";
        }
        int oxygen = Math.max(0, state.getOxygen() - 1);
        state.setOxygen(oxygen);
        if (oxygen == 0) {
            diving = false;
            step = 0;
            state.setOxygen(GameState.MAX_OXYGEN);
            return "Slepá zatopená chodba! Došel kyslík, vrátil ses na hladinu a ponor musíš začít znovu. Přístroj byl doplněn.";
        }
        return "Slepá zatopená chodba! Ztratil jsi jeden dílek kyslíku a vrátil ses na poslední rozcestí, kde můžeš zvolit druhou odbočku. Kyslík: "
                + oxygen + "/" + GameState.MAX_OXYGEN + ".";
    }

    private static String describePartialRoute() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROUTE.length(); i++) {
            if (sb.length() > 0) {
                sb.append(" -> ");
            }
            if (i == 2 || i == 4) {
                sb.append("[nečitelné]");
            } else {
                sb.append(ROUTE.charAt(i) == 'L' ? "vlevo" : "vpravo");
            }
        }
        return sb.toString();
    }
}
