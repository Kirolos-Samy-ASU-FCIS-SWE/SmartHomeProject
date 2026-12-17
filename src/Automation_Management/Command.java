package Automation_Management;

import java.io.Serializable;

/**
 * Command pattern: encapsulates a request as an object so rules and scenes can execute it later.
 */
public interface Command extends Serializable {
    void execute();

    String getDescription();
}
