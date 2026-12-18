package Household_Services;

import Automation_Management.Scene;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reusable, Command-backed room-wide actions (Good Night, Away, custom scenes). */
public class SceneCatalog implements Serializable {
    private static final long serialVersionUID = 1L;

    private final LinkedHashMap<String, Scene> scenesById = new LinkedHashMap<>();

    public boolean addScene(Scene scene) {
        if (scene == null) {
            throw new IllegalArgumentException("scene is required");
        }
        if (scenesById.containsKey(scene.getSceneId())) {
            return false;
        }
        scenesById.put(scene.getSceneId(), scene);
        return true;
    }

    public Scene findSceneById(String sceneId) {
        return sceneId == null ? null : scenesById.get(sceneId);
    }

    public boolean applyScene(String sceneId) {
        if (sceneId == null || sceneId.isBlank()) {
            throw new IllegalArgumentException("sceneId is required");
        }
        Scene scene = findSceneById(sceneId);
        if (scene == null) {
            return false;
        }
        scene.apply();
        return true;
    }

    public Map<String, Scene> getScenesById() {
        return Collections.unmodifiableMap(scenesById);
    }
}
