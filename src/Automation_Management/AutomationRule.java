package Automation_Management;

import Core_Contracts.IdGenerator;
import java.time.LocalTime;

/** A rule owns its condition (matches) and its stored Command (trigger). */
public final class AutomationRule {
    public enum Operator {
        GREATER_THAN,
        LESS_THAN;

        boolean evaluate(double reading, double threshold) {
            return this == GREATER_THAN ? reading > threshold : reading < threshold;
        }
    }

    private final String ruleId = IdGenerator.newId();
    private final String name;
    private final RuleTriggerType triggerType; //EVENT or SCHEDULE
    private final Operator operator; // GREATER_THAN or LESS_THAN
    private final double threshold;
    private final Schedule schedule;
    private final Command action; // execute() method
    private boolean enabled = true;

    private AutomationRule(String name, RuleTriggerType triggerType, Operator operator,
                          double threshold, Schedule schedule, Command action) {
        if (name == null || name.equals("") || triggerType == null || action == null) {
            throw new IllegalArgumentException("name, triggerType and action are required");
        }
        if (triggerType == RuleTriggerType.EVENT && operator == null) {
            throw new IllegalArgumentException("event rules require an operator");
        }
        if (triggerType == RuleTriggerType.SCHEDULE && schedule == null) {
            throw new IllegalArgumentException("schedule rules require a schedule");
        }
        this.name = name;
        this.triggerType = triggerType;
        this.operator = operator;
        this.threshold = threshold;
        this.schedule = schedule;
        this.action = action;
    }

    public static AutomationRule forEvent(String name, Operator operator, double threshold, Command action) {
        return new AutomationRule(name, RuleTriggerType.EVENT, operator, threshold, null, action);
    }

    public static AutomationRule forSchedule(String name, Schedule schedule, Command action) {
        return new AutomationRule(name, RuleTriggerType.SCHEDULE, null, 0.0, schedule, action);
    }

    /** SRP: the rule, not the engine, decides whether a reading matches. */
    public boolean matches(double reading) {
        return enabled && triggerType == RuleTriggerType.EVENT && operator.evaluate(reading, threshold);
    }

    public boolean isDue(LocalTime now) {
        return enabled && triggerType == RuleTriggerType.SCHEDULE && schedule.isDue(now);
    }

    public void trigger() { if (enabled) { action.execute(); } }
    public void enable() { enabled = true; }
    public void disable() { enabled = false; }
    public String getId() { return ruleId; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public String getActionDescription() { return action.getDescription(); }

    public String describeCondition() {
        if (triggerType == RuleTriggerType.SCHEDULE) { return schedule.getDescription(); }
        return (operator == Operator.GREATER_THAN ? "> " : "< ") + threshold;
    }

    @Override
    public String toString() {
        return "Rule ID: " + ruleId + ", Name: " + name
                + ", Type: " + triggerType + ", Enabled: " + enabled;
    }
}
