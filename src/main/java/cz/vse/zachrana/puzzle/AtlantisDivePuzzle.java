package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Atlantis: prohlédnutí přídě odhalí trasu, ponor je série voleb vlevo/vpravo.
 * Akce: prohledni (pride), ponor, vlevo, vpravo (i jako jdi/plav + směr), vyplav.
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
            if (!state.isItemCollected("kvantovy_kondenzator")) {
                return "Kvantový kondenzátor jsi vynesl z vraku - seber ho příkazem 'vezmi kondenzator'.";
            }
            return "Kvantový kondenzátor už máš u sebe, můžeš se vrátit na loď ('let mustek').";
        }
        if (!state.hasFlag(FLAG_SCHEMA_READ)) {
            return "Než se ponoříš, prohlédni vyčnívající příď vraku ('prohledni prid') - je na ní schéma chodeb.";
        }
        return "Ponoř se ('ponor') a drž se trasy ze schématu: " + describeRoute() + ".";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (isSolved(state)) {
            if ("prohledni".equals(action)) {
                return "Zatopenou strojovnu Kormoránu už jsi prohledal. Trasa ze schématu vedla: " + describeRoute() + ".";
            }
            return "Ponor do strojovny už máš úspěšně za sebou.";
        }
        switch (action) {
            case "prohledni":
                return inspect(target, state);
            case "ponor":
                diving = true;
                step = 0;
                return "Zadržel jsi dech a ponořil ses do zatopeného trupu lodi Kormorán (kyslík: "
                        + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").\n"
                        + "Před tebou se chodba dělí na dvě větve - pokračuj příkazem 'vlevo' nebo 'vpravo' (případně 'vyplav').";
            case "vyplav":
                if (!diving) {
                    return "Nejsi pod vodou, stojíš u hladiny vedle přídě vraku.";
                }
                diving = false;
                step = 0;
                return "Vyplaval jsi zpět na hladinu a zhluboka se nadechl (zbývající zásoba kyslíku: "
                        + state.getOxygen() + "/" + GameState.MAX_OXYGEN + ").";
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
                return diving
                        ? "Pod vodou volíš odbočku: napiš 'vlevo' nebo 'vpravo' (nebo 'vyplav')."
                        : "Nejdřív se musíš ponořit do vraku příkazem 'ponor'.";
            default:
                return unknownAction(action);
        }
    }

    private String inspect(String target, GameState state) {
        if (matches(target, "prid", "lod", "vrak", "schema")) {
            state.addFlag(FLAG_SCHEMA_READ);
            return "Na rezavém plášti přídě lodi Kormorán je vyryté nouzové schéma zatopených chodeb ke strojovně.\n"
                    + "Bezpečná trasa: " + describeRoute() + ".\n"
                    + "Do trupu se ponoříš příkazem 'ponor'.";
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
                        + "uvolnil ho a vyplaval s ním zpět na hladinu.\n"
                        + "Teď ho seber do inventáře příkazem 'vezmi kondenzator'.";
            }
            return desc + " (úsek " + step + "/" + ROUTE.length() + "). Další rozcestí: 'vlevo' nebo 'vpravo'.";
        }
        int oxygen = Math.max(0, state.getOxygen() - 1);
        state.setOxygen(oxygen);
        step = 0;
        if (oxygen == 0) {
            diving = false;
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Zabočil jsi do zavalené chodby! Došel ti poslední kyslík a v temnotě zatopeného vraku jsi utonul.";
        }
        return "Slepá zatopená chodba! Musel ses rychle vrátit na začátek trupu k průrvě nad hladinou a ztratil jsi část sil "
                + "(kyslík: " + oxygen + "/" + GameState.MAX_OXYGEN + ").\n"
                + "Jsi znovu na prvním rozcestí pod vodou - pokračuj 'vlevo' nebo 'vpravo' (nebo 'vyplav' a zkontroluj příď).";
    }

    private static String describeRoute() {
        StringBuilder sb = new StringBuilder();
        for (char c : ROUTE.toCharArray()) {
            if (sb.length() > 0) {
                sb.append(" -> ");
            }
            sb.append(c == 'L' ? "vlevo" : "vpravo");
        }
        return sb.toString();
    }
}
