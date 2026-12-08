package cz.vse.zachrana.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {

    @Test
    void addRemoveAndPreventDuplicateIds() {
        Inventory inventory = new Inventory();
        Item condenser = new Item(
                "kvantovy_kondenzator",
                "Kvantový kondenzátor",
                "Součástka superpohonu",
                ItemType.DRIVE_PART,
                true,
                "lodni_mustek",
                0,
                List.of("kondenzator")
        );

        assertTrue(inventory.isEmpty());
        assertTrue(inventory.addItem(condenser));
        assertFalse(inventory.addItem(condenser));
        assertEquals(1, inventory.size());
        assertTrue(inventory.hasItem("kvantovy_kondenzator"));

        assertTrue(inventory.removeItem("kvantovy_kondenzator"));
        assertFalse(inventory.removeItem("kvantovy_kondenzator"));
        assertTrue(inventory.isEmpty());
    }

    @Test
    void findByNameMatchesWithoutDiacriticsAndViaAlias() {
        Inventory inventory = new Inventory();
        Item coat = new Item(
                "termoizolacni_plast",
                "Termoizolační plášť",
                "Ochrana před teplem a mrazem",
                ItemType.PROTECTION,
                false,
                null,
                0,
                List.of("plast", "termoizolacni plast")
        );
        inventory.addItem(coat);

        assertTrue(inventory.findByName("Termoizolacni plast").isPresent());
        assertTrue(inventory.findByName("plášť").isPresent());
        assertTrue(inventory.findByName("neexistuje").isEmpty());
    }

    @Test
    void countsDrivePartsChecksProtectionAndFormatsContents() {
        Inventory inventory = new Inventory();
        assertEquals("Inventář je prázdný.", inventory.formatContents());
        assertFalse(inventory.hasProtection());
        assertEquals(0, inventory.countDriveParts());

        inventory.addItem(new Item("jadro", "Jádro", "", ItemType.DRIVE_PART, true, "lodni_mustek", 0, List.of()));
        inventory.addItem(new Item("tepelny_regulator", "Tepelný regulátor", "", ItemType.DRIVE_PART, true, "lodni_mustek", 0, List.of()));
        inventory.addItem(new Item("termoizolacni_plast", "Termoizolační plášť", "", ItemType.PROTECTION, false, null, 0, List.of()));

        assertEquals(2, inventory.countDriveParts());
        assertTrue(inventory.hasProtection());
        assertEquals(2, inventory.getByType(ItemType.DRIVE_PART).size());
        assertEquals("Jádro, Tepelný regulátor, Termoizolační plášť", inventory.formatContents());
    }
}
