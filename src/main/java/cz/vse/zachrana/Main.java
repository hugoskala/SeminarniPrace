package cz.vse.zachrana;

import cz.vse.zachrana.model.GameState;

public class Main {

    public static void main(String[] args) {
        GameState state = new GameState();
        System.out.println("Záchrana z neznámé soustavy");
        System.out.println("Lokalita: " + state.getCurrentLocationId());
        System.out.println("Palivo: " + state.getFuel());
    }
}
