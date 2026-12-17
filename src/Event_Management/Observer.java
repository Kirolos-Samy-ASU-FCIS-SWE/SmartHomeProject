package Event_Management;

import java.io.Serializable;

/**
 * Observer pattern: objects that want to react to automation events implement this.
 */
public interface Observer extends Serializable {
    void onUpdate(AutomationEvent event);
}
