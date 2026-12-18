package Event_Management;

/** Observer pattern: publishes numeric readings to registered observers. */
public interface Subject {
    boolean addObserver(Observer observer);

    boolean removeObserver(Observer observer);

    void notifyObservers(double reading);
}
