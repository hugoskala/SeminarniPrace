package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Riddle;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * Brrakis: Spargar si chce ověřit, zda hráč zná poušť — položí náhodnou hádanku se dvěma pokusy
 * (při první chybě sáhne po zbrani, při druhé hráče zastřelí). Po jejím vyřešení naučí hráče písečnou chůzi.
 * Samotný přechod k vraku je časovaná sekvence kroků v rytmu (1,0 - 3,5 s) s náhlými otřesy,
 * při kterých musí hráč rychle napsat 'stuj' (do 2,5 s). Tři chyby přivolají smrtícího červa.
 * Akce: mluv (spargar), prozkoumat, prejdi/jdi (pisek/vrak), krok, stuj, nebo odpověď na hádanku.
 */
public class BrrakisDesertPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "brrakis";
    public static final String FLAG_WRECK_REACHED = "brrakis_wreck_reached";
    public static final String FLAG_RIDDLE_WARNED = "brrakis_riddle_warned";
    public static final String RIDDLE_FLAG_PREFIX = "brrakis_riddle:";

    public static final int TOTAL_STEPS = 6;
    public static final int MAX_THREAT = 3;
    public static final long MIN_STEP_MS = 1000L;
    public static final long MAX_STEP_MS = 3500L;
    public static final long TREMOR_LIMIT_MS = 2500L;
    private static final int TREMOR_CHANCE_PERCENT = 45;

    private final List<Riddle> riddles;
    private final Random random;
    private final LongSupplier clockMs;

    // Běhový stav přechodu pouště (neukládá se - po načtení hry se přechod začíná znovu)
    private boolean crossing = false;
    private int step = 0;
    private int wormThreat = 0;
    private boolean shaking = false;
    private boolean justSurvivedTremor = false;
    private int tremorsCount = 0;
    private long lastPromptTimeMs = 0L;

    public BrrakisDesertPuzzle() {
        this(List.of(), new Random(), System::currentTimeMillis);
    }

    public BrrakisDesertPuzzle(List<Riddle> riddles) {
        this(riddles, new Random(), System::currentTimeMillis);
    }

    public BrrakisDesertPuzzle(List<Riddle> riddles, Random random) {
        this(riddles, random, System::currentTimeMillis);
    }

    public BrrakisDesertPuzzle(List<Riddle> riddles, Random random, LongSupplier clockMs) {
        super(PLANET_ID);
        this.riddles = riddles != null ? List.copyOf(riddles) : List.of();
        this.random = Objects.requireNonNull(random, "Random nesmí být null.");
        this.clockMs = Objects.requireNonNull(clockMs, "Clock nesmí být null.");
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_WRECK_REACHED);
    }

    public boolean isCrossing() {
        return crossing;
    }

    public boolean isShaking() {
        return shaking;
    }

    public int getStep() {
        return step;
    }

    public int getWormThreat() {
        return wormThreat;
    }

    @Override
    public void resetRuntimeState() {
        crossing = false;
        step = 0;
        wormThreat = 0;
        shaking = false;
        justSurvivedTremor = false;
        tremorsCount = 0;
        lastPromptTimeMs = 0L;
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
            return "Na Brrakisu jsi dokončil vše potřebné — Fázový stabilizátor máš v inventáři a palivo je v nádrži. "
                    + "Vrať se na Lodní můstek ('let mustek').";
        }
        if (crossing) {
            if (shaking) {
                return "ZEMĚ SE KLEPE! Okamžitě napiš 'stuj' (do 2,5 s)!";
            }
            if (step == 0) {
                return "Stojíš na kraji dun. Vyraz prvním příkazem 'krok' a pak drž rytmus (1,0 - 3,5 s).";
            }
            return "Jsi uprostřed dun (krok " + step + "/" + TOTAL_STEPS + "). Piš 'krok' každých 1,0 - 3,5 s, při otřesu rychle 'stuj'.";
        }
        if (!state.isHasSandwalk()) {
            Optional<Riddle> activeRiddle = getActiveRiddle(state);
            if (activeRiddle.isPresent()) {
                String warning = state.hasFlag(FLAG_RIDDLE_WARNED)
                        ? " Pozor, Spargar drží ruku pod kabátem na zbrani — máš poslední pokus!"
                        : "";
                return "Spargar si tě zkouší hádankou: „" + activeRiddle.get().getQuestion()
                        + "“ Napiš přímo svou odpověď." + warning;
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
        if (!PLANET_ID.equals(state.getCurrentLocationId())) {
            return Optional.empty();
        }
        if (crossing) {
            String normalized = TextNormalizer.normalize(input);
            if (normalized.equals("krok")) {
                return Optional.of(takeStep(state));
            }
            if (normalized.equals("stuj")) {
                return Optional.of(stopForTremor(state));
            }
            if (shaking) {
                shaking = false;
                justSurvivedTremor = true;
                return Optional.of(applyMistake("V panice jsi místo 'stuj' zaškobrtl! Červ zachytil vibrace!", state));
            }
            if (step == 0) {
                return Optional.of("Stojíš na kraji dun. Napiš 'krok', až budeš připraven vyrazit.");
            }
            return Optional.of(applyMistake("Zakopnul jsi v sypkém písku! Drž rytmus příkazem 'krok' (1,0 - 3,5 s).", state));
        }
        if (state.isHasSandwalk()) {
            return Optional.empty();
        }
        Optional<Riddle> activeRiddle = getActiveRiddle(state);
        if (activeRiddle.isEmpty()) {
            return Optional.empty();
        }
        if (activeRiddle.get().matchesAnswer(input)) {
            boolean wasWarned = state.hasFlag(FLAG_RIDDLE_WARNED);
            state.removeFlag(FLAG_RIDDLE_WARNED);
            state.setHasSandwalk(true);
            String reaction = wasWarned
                    ? "Domorodec Spargar pomalu pustil zbraň pod kabátem a napětí v jeho tváři povolilo. "
                    + "Uznale pokýval hlavou: „Správně! Přece jen poušti rozumíš — máš právo po ní kráčet.“\n"
                    : "Domorodec Spargar uznale pokýval hlavou: „Správně! Poušti rozumíš — máš právo po ní kráčet.“\n";
            return Optional.of(reaction
                    + "Spargar ti na kraji písku ukazuje lámavý, klouzavý krok písečné chůze:\n"
                    + "„Drž klidné tempo — ani moc rychle, ani moc pomalu. A jakmile se pod tebou zachvěje země, okamžitě znehybni!“\n"
                    + "Teď už můžeš vyrazit přes duny k tankeru příkazem 'jdi vrak'.");
        }
        if (state.hasFlag(FLAG_RIDDLE_WARNED)) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return Optional.of("Domorodec Spargar si pohrdavě odfrkl: „Tak přece. Poušť neznáš — na mé planetě nemáš co dělat.“\n"
                    + "Jedním plynulým pohybem vytáhl zpod kabátu zbraň a bez váhání tě zastřelil. "
                    + "Tvé tělo kleslo na rozpálenou skálu a brzy ho zavál horký písek Brrakisu.");
        }
        state.addFlag(FLAG_RIDDLE_WARNED);
        return Optional.of("Domorodec Spargar se temně zamračil a pomalu sáhl pod kabát, kde se zaleskla pažba zbraně.\n"
                + "„Špatně, cizinče. Kdo nezná poušť, nemá na mé planetě co dělat.“\n"
                + "Jeho prsty sevřely rukojeť zbraně. „Dám ti ještě jeden poslední pokus — rozmysli si dobře, co řekneš.“\n"
                + "(Napiš přímo svou odpověď, nebo si hádanku připomeň příkazem 'mluv spargar'.)");
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (crossing) {
                    return "Jsi uprostřed otevřených dun — Spargar zůstal daleko na skalách! Soustřeď se na přechod ('krok' / 'stuj').";
                }
                if (matches(target, "spargar", "domorod", "poutnik")) {
                    return talkToSpargar(state);
                }
                return "S kým chceš mluvit? (spargar)";
            case "prozkoumat":
            case "prohledni":
                if (crossing) {
                    return "Teď jsi uprostřed dun a nemůžeš nic zkoumat — "
                            + (shaking ? "ZEMĚ SE KLEPE, okamžitě napiš 'stuj'!" : "pokračuj v rytmu příkazem 'krok'.");
                }
                if (matches(target, "vrak", "tanker")) {
                    if (isSolved(state)) {
                        return "Stojíš u rozlomeného trupu mezihvězdného tankeru. Nákladový prostor se stabilizátorem a palivem je otevřený.";
                    }
                    return "Za dunami leží rozlomený trup mezihvězdného tankeru staré výpravy. Skener v něm hlásí Fázový stabilizátor "
                            + "a dvě neporušené buňky paliva, ale dělí tě od něj otevřený písek.";
                }
                return "Písek mezi skalami a tankerem se občas zachvěje, jako by pod ním plavalo něco obrovského. "
                        + (state.isHasSandwalk()
                        ? "S písečnou chůzí od Spargara už přes něj dokážeš přejít - vyraz příkazem 'jdi vrak'."
                        : "Vkročit tam bez přípravy by znamenalo jistou smrt - raději se nejdřív poraď se Spargarem.");
            case "prejdi":
            case "jdi":
                return cross(target, state);
            case "krok":
                return takeStep(state);
            case "stuj":
                return stopForTremor(state);
            default:
                return unknownAction(action);
        }
    }

    private String talkToSpargar(GameState state) {
        if (isSolved(state)) {
            return "Domorodec Spargar: Písečnou chůzi už máš v krvi a náklad z tankeru je tvůj. "
                    + "Mrtvým už to palivo ani stabilizátor nepomůžou — využij je líp než oni a vrať se na svou loď ('let mustek').";
        }
        if (state.isHasSandwalk()) {
            return "Domorodec Spargar: Písečnou chůzi už ode mě znáš — drž klidný rytmus (1,0 - 3,5 s) "
                    + "a při otřesu písku okamžitě znehybni ('stuj'). Vyraz příkazem 'jdi vrak'.";
        }
        if (riddles.isEmpty()) {
            state.setHasSandwalk(true);
            return "Domorodec Spargar: Viděl jsem ten váš tanker padat z nebe. Přeživší se rozběhli přes duny ke skalám, "
                    + "jenže pravidelný dusot bot přivolá červy během pár vteřin.\n"
                    + "Spargar ti na kraji písku ukazuje lámavý, klouzavý krok písečné chůze! "
                    + "Teď už můžeš vyrazit přes duny k tankeru příkazem 'jdi vrak'.";
        }

        Optional<Riddle> existingRiddle = getActiveRiddle(state);
        if (existingRiddle.isPresent()) {
            if (state.hasFlag(FLAG_RIDDLE_WARNED)) {
                return "Domorodec Spargar stojí napjatě s rukou pod kabátem na zbrani: „Poslední šance, cizinče. "
                        + "Dokaž mi, že znáš poušť, jinak odsud živý neodejdeš:“\n"
                        + "„" + existingRiddle.get().getQuestion() + "“\n"
                        + "(Napiš přímo svou odpověď — je to tvůj poslední pokus!)";
            }
            return "Domorodec Spargar: „Stále čekám na tvou odpověď, cizinče. Dokaž mi, že znáš poušť:“\n"
                    + "„" + existingRiddle.get().getQuestion() + "“\n"
                    + "(Napiš přímo svou odpověď.)";
        }

        Riddle chosen = riddles.get(random.nextInt(riddles.size()));
        state.addFlag(RIDDLE_FLAG_PREFIX + chosen.getId());
        return "Domorodec Spargar si tě podezřívavě přeměří, ruku nenápadně poblíž okraje dlouhého kabátu.\n"
                + "„Viděl jsem ten váš tanker padat z nebe. Přeživší se rozběhli přes duny ke skalám, "
                + "jenže pravidelný dusot bot přivolá červy během pár vteřin.\n"
                + "Než tě pustím dál a naučím tě písečnou chůzi, potřebuju si otestovat, jestli vůbec znáš poušť. "
                + "Ti, co ji neznají, nemají na mé planetě co dělat — a já tu vetřelce nestrpím. Uhádni mou hádanku:“\n"
                + "„" + chosen.getQuestion() + "“\n"
                + "(Napiš přímo svou odpověď — pozor, máš jen dva pokusy.)";
    }

    private String cross(String target, GameState state) {
        if (crossing) {
            return formatStatusBar() + "\n"
                    + (shaking
                    ? "!!! ZEMĚ SE KLEPE !!! Okamžitě napiš 'stuj'!"
                    : "Už přecházíš otevřené duny. Pokračuj příkazem 'krok' (v rytmu 1,0 - 3,5 s).");
        }
        if (!matches(target, "pisek", "pisk", "poust", "duny", "vrak", "tanker")) {
            return "Kam chceš vyrazit? Za dunami leží tanker - napiš 'jdi vrak' nebo 'jdi pisek'.";
        }
        if (isSolved(state)) {
            return "Už stojíš přímo u vraku tankeru a na Brrakisu máš vše hotové. Můžeš se vrátit na Lodní můstek ('let mustek').";
        }
        if (!state.isHasSandwalk()) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Vkročil jsi na otevřený písek běžným pravidelným krokem. Duny kolem tebe se okamžitě propadly "
                    + "a obří pouštní červ tě stáhl do hlubin.";
        }

        resetRuntimeState();
        crossing = true;
        return "Sestoupil jsi ze skal na okraj rozpálených dun. Před tebou leží vrak tankeru (" + TOTAL_STEPS + " kroků).\n\n"
                + "PRAVIDLA PÍSEČNÉ CHŮZE:\n"
                + "  - Piš 'krok' v rytmu: vždy po 1,0 až 3,5 sekundách (ani moc rychle, ani moc pomalu).\n"
                + "  - Jakmile se ZEMĚ ZAČNE KLEPAT, okamžitě napiš 'stuj' (do 2,5 sekundy)!\n"
                + "  - Při " + MAX_THREAT + ". chybě tě vystopuje a zabije obří pouštní červ.\n\n"
                + formatStatusBar() + "\n"
                + "Až budeš připraven, vyraz prvním příkazem 'krok'!";
    }

    private String takeStep(GameState state) {
        if (isSolved(state)) {
            return "Už stojíš u vraku tankeru, přechod pouště i průzkum Brrakisu máš za sebou. Vrať se na Lodní můstek ('let mustek').";
        }
        if (!crossing) {
            return "Ještě jsi nevstoupil na písek. K vraku vyraz příkazem 'jdi vrak'.";
        }

        long now = clockMs.getAsLong();

        // První krok jen spustí stopky, aby měl hráč čas přečíst si pravidla
        if (step == 0) {
            step = 1;
            lastPromptTimeMs = now;
            return formatStatusBar() + "\n"
                    + "Vyrazil jsi ze skal na otevřený písek. Drž klidný rytmus — další 'krok' udělej za 1,0 - 3,5 s.";
        }

        if (shaking) {
            shaking = false;
            justSurvivedTremor = true;
            return applyMistake("Země se klepala a ty jsi udělal krok místo zastavení!", state);
        }

        long elapsed = now - lastPromptTimeMs;
        if (elapsed < MIN_STEP_MS) {
            return applyMistake("Příliš rychle (" + formatSeconds(elapsed)
                    + " s)! Pravidelný dusot přilákal červa blíž!", state);
        }
        if (elapsed > MAX_STEP_MS) {
            return applyMistake("Příliš pomalu (" + formatSeconds(elapsed)
                    + " s)! Ztratil jsi rytmus písečné chůze a písek se pod tebou pohnul!", state);
        }

        step++;
        if (step >= TOTAL_STEPS) {
            resetRuntimeState();
            state.addFlag(FLAG_WRECK_REACHED);
            return "Posledním klouzavým krokem (" + formatSeconds(elapsed)
                    + " s) jsi doskočil na ocelový trup tankeru! Pod pískem to naposledy zadunělo, ale k vraku se červ nedostane.\n"
                    + "Fázový stabilizátor byl přidán do inventáře a dvě nádrže paliva rovnou doplnily nádrž lodi o 2 jednotky paliva.\n\n"
                    + "Z vraku tankeru jsi zachránil všechno použitelné a na Brrakisu jsi dokončil vše potřebné. "
                    + "Vlečný svazek tě odsud bezpečně vytáhne zpět na Lodní můstek příkazem 'let mustek'.";
        }

        boolean triggerTremor = !justSurvivedTremor
                && ((step == TOTAL_STEPS - 1 && tremorsCount == 0)
                || (step >= 2 && random.nextInt(100) < TREMOR_CHANCE_PERCENT));

        lastPromptTimeMs = now;
        if (triggerTremor) {
            shaking = true;
            tremorsCount++;
            return formatStatusBar() + "\n"
                    + "Tichý, klouzavý krok vpřed (" + formatSeconds(elapsed) + " s).\n\n"
                    + "!!! ZEMĚ SE KLEPE !!! Pod dunou se k tobě řítí obří stín!\n"
                    + ">>> OKAMŽITĚ ZASTAV! Napiš 'stuj' (do 2,5 s)!";
        }

        justSurvivedTremor = false;
        return formatStatusBar() + "\n"
                + "Tichý, klouzavý krok vpřed (" + formatSeconds(elapsed) + " s). "
                + "Pokračuj příkazem 'krok' (za 1,0 - 3,5 s).";
    }

    private String stopForTremor(GameState state) {
        if (isSolved(state)) {
            return "Už stojíš v bezpečí u vraku tankeru a na Brrakisu máš vše hotové. Můžeš se vrátit na Lodní můstek ('let mustek').";
        }
        if (!crossing) {
            return "Nejsi v otevřeném písku. K vraku vyraz příkazem 'jdi vrak'.";
        }

        long now = clockMs.getAsLong();
        if (!shaking) {
            if (step > 0) {
                lastPromptTimeMs = now;
            }
            return formatStatusBar() + "\n"
                    + "Země se teď neklepe, nemusíš stát. Pokračuj v rytmu příkazem 'krok' (za 1,0 - 3,5 s).";
        }

        long elapsed = now - lastPromptTimeMs;
        shaking = false;
        justSurvivedTremor = true;

        if (elapsed > TREMOR_LIMIT_MS) {
            return applyMistake("Zastavil jsi příliš pozdě (" + formatSeconds(elapsed)
                    + " s > 2,5 s)! Červ tě ucítil!", state);
        }

        lastPromptTimeMs = now;
        return formatStatusBar() + "\n"
                + "Znehybněl jsi včas (" + formatSeconds(elapsed)
                + " s)! Písek se zvedl jen pár metrů od tebe, ale červ ztratil stopu a odplul do hlubin.\n"
                + "Pokračuj v rytmu příkazem 'krok' (za 1,0 - 3,5 s).";
    }

    private String applyMistake(String reason, GameState state) {
        wormThreat++;
        if (wormThreat >= MAX_THREAT) {
            resetRuntimeState();
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return reason + "\n"
                    + "Třetí chyba v písku! Duna pod tebou se propadla a obří pouštní červ tě stáhl do hlubin.";
        }
        lastPromptTimeMs = clockMs.getAsLong();
        String warning = wormThreat == MAX_THREAT - 1
                ? "Červ je přímo pod tebou — ještě jedna chyba a je konec!"
                : "Písek v dálce se pohnul, červ se blíží!";
        return formatStatusBar() + "\n"
                + reason + " " + warning + "\n"
                + "Srovnej dech a pokračuj příkazem 'krok' (za 1,0 - 3,5 s).";
    }

    private String formatStatusBar() {
        StringBuilder path = new StringBuilder("[");
        for (int i = 0; i < TOTAL_STEPS; i++) {
            if (i < step) {
                path.append('=');
            } else if (i == step) {
                path.append('o');
            } else {
                path.append('-');
            }
        }
        path.append(']');

        StringBuilder threat = new StringBuilder("[");
        for (int i = 0; i < MAX_THREAT; i++) {
            threat.append(i < wormThreat ? 'X' : '-');
        }
        threat.append(']');

        return path + " Krok " + step + "/" + TOTAL_STEPS
                + " | Ohrožení červa: " + threat + " " + wormThreat + "/" + MAX_THREAT;
    }

    private static String formatSeconds(long millis) {
        return String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", millis / 1000.0);
    }
}
