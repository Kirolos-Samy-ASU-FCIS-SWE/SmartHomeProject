package Event_Management;

/**
 * Observer pattern: event sources keep a list of observers and publish updates to them.
 */
public interface Subject {
    boolean addObserver(Observer observer);

    boolean removeObserver(Observer observer);

    void notifyObservers(AutomationEvent event);
}
