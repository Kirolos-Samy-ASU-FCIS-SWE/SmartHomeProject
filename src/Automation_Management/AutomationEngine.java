package Automation_Management;

import Event_Management.Observer;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/**
 * Observer + Command invoker: evaluates rules, applies scenes and logs history.
 */
public final class AutomationEngine implements Observer { // Observer onUpdate()
    private final HashMap<String, Scene> scenesById = new HashMap<>();
    private final ArrayList<AutomationRule> rules = new ArrayList<>();
    private final ArrayList<String> history = new ArrayList<>();
    private final HashSet<String> firedScheduleSlots = new HashSet<>();

    public boolean addScene(Scene scene) {
        if (scene == null || scenesById.containsKey(scene.getId())) {
            return false;
        }
        scenesById.put(scene.getId(), scene);
        return true;
    }

    public Scene findSceneById(String sceneId) {
        return sceneId == null ? null : scenesById.get(sceneId);
    }

    public boolean removeScene(String sceneId) {
        return sceneId != null && scenesById.remove(sceneId) != null;
    }

    public HashMap<String, Scene> getScenesById() {
        return scenesById;
    }

    public boolean applyScene(String sceneId) {
        Scene scene = findSceneById(sceneId);
        if (scene == null) {
            return false;
        }
        scene.apply();
        history.add("Scene applied: " + scene.getName());
        return true;
    }

    public boolean registerRule(AutomationRule rule) {
        return rule != null && !rules.contains(rule) && rules.add(rule);
    }

    @Override
    public void onUpdate(double reading) {
        for (AutomationRule rule : rules) {
            if (rule.matches(reading)) {
                rule.trigger();
                history.add(rule.getName() + " triggered by reading " + reading);
            }
        }
    }

    public void processSchedules(LocalTime now) {
        if (now == null) {
            return;
        }
        String slot = String.format("%02d:%02d", now.getHour(), now.getMinute());
        for (AutomationRule rule : rules) {
            String key = rule.getId() + "@" + slot;
            if (rule.isDue(now) && firedScheduleSlots.add(key)) {
                rule.trigger();
                history.add(rule.getName() + " triggered by schedule " + slot);
            }
        }
    }

    public List<String> getHistory() {
        return history;
    }

    public List<AutomationRule> getRules() {
        return rules;
    }

    public void clearHistory() {
        history.clear();
    }
}
