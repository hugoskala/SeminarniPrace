package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.WorldDefinition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Uchovává hádanky podle ID planety. */
public class PuzzleRegistry {

    private final Map<String, PlanetPuzzle> puzzles = new LinkedHashMap<>();

    // Registr se všemi pěti hádankami
    public static PuzzleRegistry createDefault() {
        return createDefault(null);
    }

    // Registr se všemi pěti hádankami napojený na definici světa
    public static PuzzleRegistry createDefault(WorldDefinition world) {
        PuzzleRegistry registry = new PuzzleRegistry();
        registry.register(new AtlantisDivePuzzle());
        registry.register(new AmazonVirusPuzzle());
        registry.register(new PyrosShelterPuzzle());
        registry.register(new CryonisTemplePuzzle());
        registry.register(new BrrakisDesertPuzzle(world != null ? world.getRiddles() : List.of()));
        return registry;
    }

    public void register(PlanetPuzzle puzzle) {
        if (puzzle == null) {
            throw new IllegalArgumentException("Hádanka nesmí být null.");
        }
        puzzles.put(puzzle.getPlanetId(), puzzle);
    }

    public Optional<PlanetPuzzle> find(String planetId) {
        return Optional.ofNullable(puzzles.get(planetId));
    }

    public Map<String, PlanetPuzzle> getAll() {
        return Collections.unmodifiableMap(puzzles);
    }

    public void resetAll() {
        puzzles.values().forEach(PlanetPuzzle::resetRuntimeState);
    }
}
