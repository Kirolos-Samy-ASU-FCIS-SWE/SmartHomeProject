package Automation_Management;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Scene pattern backed by the Command pattern:
 * a named scene stores command objects and executes them together later.
 */
public class Scene implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sceneId;
    private final String name;
    private final LinkedHashMap<String, Command> commandsByKey = new LinkedHashMap<>();

    public Scene(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("scene name is required");
        }
        this.sceneId = UUID.randomUUID().toString();
        this.name = name;
    }

    public boolean addCommand(String key, Command command) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("command key is required");
        }
        if (command == null) {
            throw new IllegalArgumentException("command is required");
        }
        if (commandsByKey.containsKey(key)) {
            return false;
        }
        commandsByKey.put(key, command);
        return true;
    }

    /** Executes all stored commands. Returns the number executed. */
    public int apply() {
        for (Command command : commandsByKey.values()) {
            command.execute();
        }
        return commandsByKey.size();
    }

    public String getSceneId() {
        return sceneId;
    }

    public String getName() {
        return name;
    }

    public int getCommandCount() {
        return commandsByKey.size();
    }

    public Map<String, Command> getCommandsByKey() {
        return Collections.unmodifiableMap(commandsByKey);
    }

    @Override
    public String toString() {
        return "Scene ID: " + sceneId + ", Name: " + name + ", Commands: " + commandsByKey.size();
    }
}