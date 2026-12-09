package cz.vse.zachrana;

import cz.vse.zachrana.engine.GameEngine;
import cz.vse.zachrana.io.WorldLoader;
import cz.vse.zachrana.model.WorldDefinition;

import java.io.IOException;

public class Main {

    public static void main(String[] args) {
        try {
            WorldDefinition world = new WorldLoader().load();
            GameEngine engine = new GameEngine(world);
            engine.run();
        } catch (IOException e) {
            System.err.println("Nepodařilo se načíst herní data: " + e.getMessage());
        }
    }
}
