package Automation_Management;

/** Command pattern: a stored request that scenes and rules can execute later. */
public interface Command {
    void execute();

    String getDescription();
}
