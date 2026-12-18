package Automation_Management;

import Event_Management.AutomationEvent;
import Event_Management.Observer;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Observer + Command integration point.
 * Event rules react to SensorDevice updates; schedule rules react to time checks.
 * The engine also prevents the same schedule slot from firing twice.
 */
public class AutomationEngine implements Observer, Serializable {
    private static final long serialVersionUID = 1L;

    private final ArrayList<AutomationRule> rules = new ArrayList<>();
    private final ArrayList<String> historyLog = new ArrayList<>();
    private final HashMap<String, Set<String>> firedScheduleKeys = new HashMap<>();

    @Override
    public void onUpdate(AutomationEvent event) {
        if (event == null) {
            return;
        }
        for (AutomationRule rule : new ArrayList<>(rules)) {
            if (rule.isEnabled() && rule.evaluate(event)) {
                triggerRule(rule, event.describe());
            }
        }
    }

    public boolean registerRule(AutomationRule rule) {
        if (rule == null) {
            return false;
        }
        for (AutomationRule existing : rules) {
            if (existing.getRuleId().equals(rule.getRuleId())) {
                return false;
            }
        }
        return rules.add(rule);
    }

    public boolean unregisterRule(String ruleId) {
        if (ruleId == null) {
            return false;
        }
        return rules.removeIf(rule -> rule.getRuleId().equals(ruleId));
    }

    public void processSchedules(long currentTime) {
        if (currentTime < 0) {
            throw new IllegalArgumentException("currentTime cannot be negative");
        }

        for (AutomationRule rule : new ArrayList<>(rules)) {
            if (rule.isEnabled()
                    && rule.getTriggerType() == RuleTriggerType.SCHEDULE
                    && rule.getSchedule() != null
                    && rule.getSchedule().isDue(currentTime)) {
                String key = rule.getRuleId() + "|" + rule.getSchedule().getDueKey(currentTime);
                if (firedScheduleKeys.computeIfAbsent(rule.getRuleId(), k -> new HashSet<>()).add(key)) {
                    triggerRule(rule, "schedule " + rule.getSchedule().getDescription());
                }
            }
        }
    }

    private void triggerRule(AutomationRule rule, String reason) {
        try {
            if (rule.trigger(reason)) {
                historyLog.add(rule.getName() + " triggered by " + reason);
            }
        } catch (RuntimeException ex) {
            // A failed command must not stop the rest of the automation loop.
            historyLog.add("FAILED: " + rule.getName() + " by " + reason + " (" + ex.getMessage() + ")");
        }
    }

    public List<String> getExecutionHistory() {
        return Collections.unmodifiableList(historyLog);
    }

    public List<AutomationRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    public void clearHistory() {
        historyLog.clear();
        firedScheduleKeys.clear();
    }
}