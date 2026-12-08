package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Atlantlis: prohlédnutí přídě odhalí trasu, ponor je série voleb vlevo/vpravo.
 * Akce: prohledni (pride), ponor, vlevo, vpravo (i jako jdi/plav + směr), vyplav.
 * Průběh ponoru se nikam neukládá - po načtení hry se ponor začíná znovu.
 */
public class AtlantlisDivePuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "atlantlis";
    public static final String FLAG_SCHEMA_READ = "atlantlis_schema_read";
    public static final String FLAG_SOLVED = "atlantlis_solved";

    // L = vlevo, P = vpravo
    private static final String ROUTE = "LPPLP";

    private boolean diving = false;
    private int step = 0;

    public AtlantlisDivePuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_SOLVED);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Kvantový kondenzátor už máte, na Atlantlis tu nic nezbývá.";
        }
        if (!state.hasFlag(FLAG_SCHEMA_READ)) {
            return "Než se ponoříte, prohlédněte si příď vraku - může tam být schéma trasy.";
        }
        return "Trasa ze schématu: " + describeRoute() + ". Při chybě ztratíte kyslík a začnete od začátku.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (isSolved(state)) {
            return "Ponor je už dokončený, kondenzátor je odemčený.";
        }
        switch (action) {
            case "prohledni":
                return inspect(target, state);
            case "ponor":
                diving = true;
                step = 0;
                return "Ponořujete se do vraku. Kyslík: " + state.getOxygen() + ". Zvolte směr: vlevo / vpravo.";
            case "vyplav":
                if (!diving) {
                    return "Nejste pod vodou.";
                }
                diving = false;
                step = 0;
                return "Vyplavali jste na hladinu. Kyslík: " + state.getOxygen() + ".";
            case "vlevo":
                return choose('L', state);
            case "vpravo":
                return choose('P', state);
            case "jdi":
            case "plav":
                if (target.equals("vlevo")) {
                    return choose('L', state);
                }
                if (target.equals("vpravo")) {
                    return choose('P', state);
                }
                return "Zvolte směr: vlevo / vpravo.";
            default:
                return unknownAction(action);
        }
    }

    private String inspect(String target, GameState state) {
        if (matches(target, "pride", "lod", "vrak", "schema")) {
            state.addFlag(FLAG_SCHEMA_READ);
            return "Na přídi vraku je vyryté schéma chodeb. Správná trasa: " + describeRoute() + ".";
        }
        return "Nic zajímavého jste nenašli.";
    }

    private String choose(char direction, GameState state) {
        if (!diving) {
            return "Nejdřív se musíte ponořit (ponor).";
        }
        if (ROUTE.charAt(step) == direction) {
            step++;
            if (step == ROUTE.length()) {
                diving = false;
                state.addFlag(FLAG_SOLVED);
                return "Proplavali jste celou trasou a v srdci vraku našli Kvantový kondenzátor!";
            }
            return "Správně. Pokračujete dál (" + step + "/" + ROUTE.length() + ").";
        }
        int oxygen = Math.max(0, state.getOxygen() - 1);
        state.setOxygen(oxygen);
        step = 0;
        if (oxygen == 0) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Špatná chodba! Došel vám kyslík a utonuli jste.";
        }
        return "Špatná chodba! Ztratili jste kyslík (zbývá " + oxygen + ") a vracíte se na začátek ponoru.";
    }

    private static String describeRoute() {
        StringBuilder sb = new StringBuilder();
        for (char c : ROUTE.toCharArray()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(c == 'L' ? "vlevo" : "vpravo");
        }
        return sb.toString();
    }
}
