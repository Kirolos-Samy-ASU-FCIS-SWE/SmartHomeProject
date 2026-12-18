package Automation_Management;

import Core_Contracts.IdGenerator;
import java.util.ArrayList;
import java.util.List;

/** Scene: a named list of Command objects executed together. */
public final class Scene {
    private final String sceneId = IdGenerator.newId();
    private final String name;
    private final List<Command> commands = new ArrayList<>();

    public Scene(String name) {
        if (name == null || name.equals("")) { throw new IllegalArgumentException("scene name is required"); }
        this.name = name;
    }

    public boolean addCommand(Command command) { return command != null && commands.add(command); }
    public int apply() {
        for (Command command : commands) { command.execute(); }
        return commands.size();
    }
    public String getId() { return sceneId; }
    public String getName() { return name; }
    public List<Command> getCommands() { return commands; }
    public int getCommandCount() { return commands.size(); }

    @Override
    public String toString() { return "Scene ID: " + sceneId + ", Name: " + name + ", Commands: " + commands.size(); }
}
