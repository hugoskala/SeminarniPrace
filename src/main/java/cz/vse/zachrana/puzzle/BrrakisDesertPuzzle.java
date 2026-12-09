package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Brrakis: Spargar naučí písečnou chůzi, bez ní přechod pouště znamená smrt od červů.
 * Akce: mluv (spargar), prohledni, prejdi/jdi (pisek/poust/vrak).
 * Úspěch zpřístupní Fázový stabilizátor a 2 paliva (hlídá TakeCommand podle flagu).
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
            return "U vraku tankeru už jste byli, vše podstatné je vaše.";
        }
        if (!state.isHasSandwalk()) {
            return "Poušť je plná červů. Nejdřív se zeptejte Spargara, jak přejít písek.";
        }
        return "Znáte písečnou chůzi - můžete bezpečně přejít poušť k vraku tankeru.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "spargar")) {
                    state.setHasSandwalk(true);
                    return "Spargar: Červi reagují na rytmus kroků. Naučím tě písečnou chůzi - "
                            + "našlapuj nepravidelně a nic tě neucítí.";
                }
                return "S kým chcete mluvit? (spargar)";
            case "prohledni":
                return "Za dunami je vidět trosky tankeru. Mezi vámi a vrakem je jen rozlehlý písek.";
            case "prejdi":
            case "jdi":
                return cross(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String cross(String target, GameState state) {
        if (!matches(target, "pisek", "poust", "vrak", "tanker")) {
            return "Kam chcete jít? (pisek / vrak)";
        }
        if (isSolved(state)) {
            return "Už jste u vraku.";
        }
        if (!state.isHasSandwalk()) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Vaše kroky rozhýbaly písek. Pouštní červi vás stáhli pod povrch.";
        }
        state.addFlag(FLAG_WRECK_REACHED);
        return "Písečnou chůzí jste bez povšimnutí přešli poušť. U vraku tankeru najdete Fázový stabilizátor "
                + "a dvě zásoby paliva.";
    }
}
