package cz.vse.zachrana.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.vse.zachrana.model.WorldDefinition;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class WorldLoaderTest {

    @Test
    void loadsDefaultWorldFromResources() throws IOException {
        WorldLoader loader = new WorldLoader();
        WorldDefinition world = loader.load();

        assertEquals(6, world.getLocations().size());
        assertEquals(5, world.getPlanets().size());
        assertEquals(12, world.getItems().size());
        assertEquals(8, world.getNpcs().size());
        assertEquals(6, world.getQuests().size());
        assertTrue(world.getLocation("atlantis").isPresent());
        assertTrue(world.getItem("kvantovy_kondenzator").isPresent());
    }

    @Test
    void throwsIOExceptionWhenResourceIsMissing() {
        WorldLoader loader = new WorldLoader();
        IOException ex = assertThrows(IOException.class, () -> loader.load(
                "data/nonexistent.json",
                WorldLoader.ITEMS_RESOURCE,
                WorldLoader.NPCS_RESOURCE,
                WorldLoader.QUESTS_RESOURCE
        ));
        assertTrue(ex.getMessage().contains("nonexistent.json"));
    }

    @Test
    void throwsIOExceptionWhenJsonIsMalformed() {
        ClassLoader brokenLoader = new ClassLoader(getClass().getClassLoader()) {
            @Override
            public InputStream getResourceAsStream(String name) {
                if ("broken/locations.json".equals(name)) {
                    return new ByteArrayInputStream("{ invalid json".getBytes(StandardCharsets.UTF_8));
                }
                return super.getResourceAsStream(name);
            }
        };

        WorldLoader loader = new WorldLoader(new ObjectMapper(), brokenLoader);
        assertThrows(IOException.class, () -> loader.load(
                "broken/locations.json",
                WorldLoader.ITEMS_RESOURCE,
                WorldLoader.NPCS_RESOURCE,
                WorldLoader.QUESTS_RESOURCE
        ));
    }
}
