package Automation_Management;

import Event_Management.AutomationEvent;

import java.io.Serializable;

/** Automation rule: event threshold OR schedule trigger, with a real Command as the action. */
public class AutomationRule implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ruleId;
    private final String name;
    private boolean enabled;
    private final RuleTriggerType triggerType;
    private final ConditionOperator conditionOperator;
    private final double threshold;
    private final Schedule schedule;
    private final Command actionCommand;

    private int triggerCount;
    private String lastTrigger;

    public AutomationRule(String ruleId,
                          String name,
                          RuleTriggerType triggerType,
                          ConditionOperator conditionOperator,
                          double threshold,
                          Schedule schedule,
                          Command actionCommand) {
        if (ruleId == null || ruleId.isBlank()) {
            throw new IllegalArgumentException("ruleId is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (triggerType == null) {
            throw new IllegalArgumentException("triggerType is required");
        }
        if (!Double.isFinite(threshold)) {
            throw new IllegalArgumentException("threshold must be finite");
        }
        if (actionCommand == null) {
            throw new IllegalArgumentException("actionCommand is required");
        }
        if (triggerType == RuleTriggerType.EVENT && conditionOperator == null) {
            throw new IllegalArgumentException("event rules require a conditionOperator");
        }
        if (triggerType == RuleTriggerType.SCHEDULE && schedule == null) {
            throw new IllegalArgumentException("schedule rules require a schedule");
        }

        this.ruleId = ruleId;
        this.name = name;
        this.enabled = true;
        this.triggerType = triggerType;
        this.conditionOperator = conditionOperator;
        this.threshold = threshold;
        this.schedule = schedule;
        this.actionCommand = actionCommand;
    }

    public static AutomationRule forEvent(String ruleId,
                                          String name,
                                          ConditionOperator operator,
                                          double threshold,
                                          Command actionCommand) {
        return new AutomationRule(ruleId, name, RuleTriggerType.EVENT, operator, threshold, null, actionCommand);
    }

    public static AutomationRule forSchedule(String ruleId,
                                             String name,
                                             Schedule schedule,
                                             Command actionCommand) {
        return new AutomationRule(ruleId, name, RuleTriggerType.SCHEDULE, ConditionOperator.EQUALS,
                0.0, schedule, actionCommand);
    }

    public boolean evaluate(AutomationEvent event) {
        if (!enabled || triggerType != RuleTriggerType.EVENT || event == null || !event.hasNumericValue()) {
            return false;
        }
        return conditionOperator.evaluate(event.getValue(), threshold);
    }

    /** Executes the stored command. Returns false when the rule is disabled. */
    public boolean trigger(String reason) {
        if (!enabled) {
            return false;
        }
        actionCommand.execute();
        triggerCount++;
        lastTrigger = reason;
        return true;
    }

    public void enable() {
        enabled = true;
    }

    public void disable() {
        enabled = false;
    }

    public String getRuleId() {
        return ruleId;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public RuleTriggerType getTriggerType() {
        return triggerType;
    }

    public ConditionOperator getConditionOperator() {
        return conditionOperator;
    }

    public double getThreshold() {
        return threshold;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public String getActionDescription() {
        return actionCommand.getDescription();
    }

    public int getTriggerCount() {
        return triggerCount;
    }

    public String getLastTrigger() {
        return lastTrigger;
    }

    @Override
    public String toString() {
        return "Rule ID: " + ruleId + ", Name: " + name + ", Type: " + triggerType + ", Enabled: " + enabled;
    }
}