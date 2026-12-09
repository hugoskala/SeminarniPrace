package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Úkol nebo překážka vázaná na určitou lokalitu. */
public class Quest extends GameEntity {

    private final String locationId;
    private final String completionFlag;

    @JsonCreator
    public Quest(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("locationId") String locationId,
            @JsonProperty("completionFlag") String completionFlag
    ) {
        super(id, name, description);
        this.locationId = locationId != null ? locationId : "";
        this.completionFlag = completionFlag;
    }

    public String getLocationId() {
        return locationId;
    }

    public String getCompletionFlag() {
        return completionFlag;
    }

    public boolean isCompleted(GameState state) {
        if (state == null) {
            return false;
        }
        if ("drive_repaired".equals(completionFlag)) {
            return state.isDriveRepaired() || state.hasFlag(completionFlag);
        }
        return completionFlag != null && state.hasFlag(completionFlag);
    }
}
