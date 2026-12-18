package Event_Management;

/** Observer pattern: receives a numeric sensor reading. */
public interface Observer {
    void onUpdate(double reading);
}
