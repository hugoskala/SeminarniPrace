package cz.vse.zachrana.model;

import java.util.Objects;

/** Společný předek herních entit (lokality, předměty, NPC). */
public abstract class GameEntity {

    private final String id;
    private final String name;
    private final String description;

    protected GameEntity(String id, String name, String description) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Identifikátor entity (id) nesmí být prázdný.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Název entity (name) nesmí být prázdný.");
        }
        this.id = id;
        this.name = name;
        this.description = description != null ? description : "";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        GameEntity that = (GameEntity) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id='" + id + "', name='" + name + "'}";
    }
}
