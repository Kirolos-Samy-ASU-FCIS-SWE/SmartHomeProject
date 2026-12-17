package Automation_Management;

/**
 * Type-safe threshold operators. Keeps rules away from typo-prone strings.
 */
public enum ConditionOperator {
    GREATER_THAN(">"),
    LESS_THAN("<"),
    EQUALS("==");

    private final String symbol;

    ConditionOperator(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean evaluate(double left, double right) {
        return switch (this) {
            case GREATER_THAN -> left > right;
            case LESS_THAN -> left < right;
            case EQUALS -> Math.abs(left - right) <= 1e-9;
        };
    }

    public static ConditionOperator fromSymbol(String symbol) {
        for (ConditionOperator operator : values()) {
            if (operator.symbol.equals(symbol)) {
                return operator;
            }
        }
        throw new IllegalArgumentException("Unknown condition operator: " + symbol);
    }
}
