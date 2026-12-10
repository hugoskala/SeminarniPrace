package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Riddle;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Brrakis: Spargar položí náhodnou hádanku a po jejím vyřešení naučí hráče písečnou chůzi.
 * Bez písečné chůze znamená přechod pouště smrt od červů.
 * Akce: mluv (spargar), prozkoumat, prejdi/jdi (pisek/poust/vrak), nebo přímá odpověď na hádanku.
 */
public class BrrakisDesertPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "brrakis";
    public static final String FLAG_WRECK_REACHED = "brrakis_wreck_reached";
    public static final String RIDDLE_FLAG_PREFIX = "brrakis_riddle:";

    private final List<Riddle> riddles;
    private final Random random;

    public BrrakisDesertPuzzle() {
        this(List.of(), new Random());
    }

    public BrrakisDesertPuzzle(List<Riddle> riddles) {
        this(riddles, new Random());
    }

    public BrrakisDesertPuzzle(List<Riddle> riddles, Random random) {
        super(PLANET_ID);
        this.riddles = riddles != null ? List.copyOf(riddles) : List.of();
        this.random = Objects.requireNonNull(random, "Random nesmí být null.");
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_WRECK_REACHED);
    }

    public Optional<Riddle> getActiveRiddle(GameState state) {
        if (state == null || riddles.isEmpty()) {
            return Optional.empty();
        }
        return state.getFlags().stream()
                .filter(flag -> flag.startsWith(RIDDLE_FLAG_PREFIX))
                .map(flag -> flag.substring(RIDDLE_FLAG_PREFIX.length()))
                .flatMap(id -> riddles.stream().filter(r -> r.getId().equals(id)))
                .findFirst();
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Fázový stabilizátor z vraku máš v inventáři a palivo už je připsané do nádrže - můžeš se vrátit na loď ('let mustek').";
        }
        if (!state.isHasSandwalk()) {
            Optional<Riddle> activeRiddle = getActiveRiddle(state);
            if (activeRiddle.isPresent()) {
                return "Spargar ti dal hádanku: „" + activeRiddle.get().getQuestion()
                        + "“ Napiš přímo svou odpověď.";
            }
            return "Pod pískem loví pouštní červi. Nejdřív si promluv se Spargarem na skalách ('mluv spargar').";
        }
        return "Ovládáš písečnou chůzi - vyraz přes duny k vraku tankeru příkazem 'jdi vrak'.";
    }

    @Override
    public Optional<String> handleFreeInput(String input, GameState state) {
        if (state == null || state.getStatus() != GameStatus.RUNNING) {
            return Optional.empty();
        }
        if (!PLANET_ID.equals(state.getCurrentLocationId()) || state.isHasSandwalk()) {
            return Optional.empty();
        }
        Optional<Riddle> activeRiddle = getActiveRiddle(state);
        if (activeRiddle.isEmpty()) {
            return Optional.empty();
        }
        if (activeRiddle.get().matchesAnswer(input)) {
            state.setHasSandwalk(true);
            return Optional.of("Domorodec Spargar uznale pokýval hlavou: „Správně! Poušti rozumíš.“\n"
                    + "Spargar ti na kraji písku ukazuje lámavý, klouzavý krok bez pravidelného rytmu - naučil ses písečnou chůzi! "
                    + "Teď už se přes písek k tankeru dostaneš bezpečně - vyraz příkazem 'jdi vrak'.");
        }
        return Optional.of("Domorodec Spargar zavrtěl hlavou: „To není ono. Zkus to znovu, poutníku.“\n"
                + "(Napiš přímo svou odpověď, nebo si hádanku připomeň příkazem 'mluv spargar'.)");
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "spargar", "domorod", "poutnik")) {
                    return talkToSpargar(state);
                }
                return "S kým chceš mluvit? (spargar)";
            case "prozkoumat":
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
                        ? "S písečnou chůzí od Spargara už přes něj dokážeš bezpečně přejít - vyraz příkazem 'jdi vrak'."
                        : "Vkročit tam bez přípravy by znamenalo jistou smrt - raději se nejdřív poraď se Spargarem.");
            case "prejdi":
            case "jdi":
                return cross(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String talkToSpargar(GameState state) {
        if (isSolved(state)) {
            return "Domorodec Spargar: Písečnou chůzi už máš v krvi a náklad z tankeru je tvůj. "
                    + "Mrtvým už to palivo ani stabilizátor nepomůžou — využij je líp než oni.";
        }
        if (state.isHasSandwalk()) {
            return "Domorodec Spargar: Písečnou chůzi už ode mě znáš. "
                    + "Teď se přes duny k tankeru dostaneš bezpečně - vyraz příkazem 'jdi vrak'.";
        }
        if (riddles.isEmpty()) {
            state.setHasSandwalk(true);
            return "Domorodec Spargar: Viděl jsem ten váš tanker padat z nebe. Přeživší se rozběhli přes duny ke skalám, "
                    + "jenže pravidelný dusot bot přivolá červy během pár vteřin.\n"
                    + "Spargar ti na kraji písku ukazuje lámavý, klouzavý krok bez pravidelného rytmu - naučil ses písečnou chůzi! "
                    + "Teď už se přes písek k tankeru dostaneš bezpečně - vyraz příkazem 'jdi vrak'.";
        }

        Optional<Riddle> existingRiddle = getActiveRiddle(state);
        if (existingRiddle.isPresent()) {
            return "Domorodec Spargar: Stále čekám na tvou odpověď, poutníku:\n"
                    + "„" + existingRiddle.get().getQuestion() + "“\n"
                    + "(Napiš přímo svou odpověď.)";
        }

        Riddle chosen = riddles.get(random.nextInt(riddles.size()));
        state.addFlag(RIDDLE_FLAG_PREFIX + chosen.getId());
        return "Domorodec Spargar: Viděl jsem ten váš tanker padat z nebe. Přeživší se rozběhli přes duny ke skalám, "
                + "jenže pravidelný dusot bot přivolá červy během pár vteřin.\n"
                + "Naučím tě písečnou chůzi, ale nejdřív mi dokaž, že poušti rozumíš. Uhádni mou hádanku:\n"
                + "„" + chosen.getQuestion() + "“\n"
                + "(Napiš přímo svou odpověď.)";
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
                + "Fázový stabilizátor byl přidán do inventáře a dvě nádrže paliva rovnou doplnily nádrž lodi o 2 jednotky paliva.";
    }
}
