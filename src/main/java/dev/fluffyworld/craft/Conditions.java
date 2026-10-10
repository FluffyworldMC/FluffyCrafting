package dev.fluffyworld.craft;

import dev.fluffyworld.hook.PlaceholderHook;
import org.bukkit.entity.Player;

import java.util.List;

public final class Conditions {

    private static final String[] OPERATORS = {">=", "<=", "==", "!=", ">", "<"};

    private Conditions() {
    }

    public static boolean pass(Player player, List<String> conditions, PlaceholderHook placeholders) {
        if (conditions == null || conditions.isEmpty()) {
            return true;
        }
        for (String condition : conditions) {
            if (condition == null || condition.isBlank()) {
                continue;
            }
            if (!placeholders.enabled() && condition.contains("%")) {
                return false;
            }
            String resolved = placeholders.apply(player, condition);
            if (!compare(resolved)) {
                return false;
            }
        }
        return true;
    }

    private static boolean compare(String text) {
        for (String operator : OPERATORS) {
            int index = text.indexOf(operator);
            if (index < 0) {
                continue;
            }
            String left = text.substring(0, index).trim();
            String right = text.substring(index + operator.length()).trim();
            return compare(left, right, operator);
        }
        return false;
    }

    private static boolean compare(String left, String right, String operator) {
        Double leftNumber = number(left);
        Double rightNumber = number(right);
        if (leftNumber != null && rightNumber != null) {
            int compared = Double.compare(leftNumber, rightNumber);
            return switch (operator) {
                case ">=" -> compared >= 0;
                case "<=" -> compared <= 0;
                case ">" -> compared > 0;
                case "<" -> compared < 0;
                case "==" -> compared == 0;
                case "!=" -> compared != 0;
                default -> false;
            };
        }
        int compared = left.compareToIgnoreCase(right);
        return switch (operator) {
            case ">=" -> compared >= 0;
            case "<=" -> compared <= 0;
            case ">" -> compared > 0;
            case "<" -> compared < 0;
            case "==" -> left.equalsIgnoreCase(right);
            case "!=" -> !left.equalsIgnoreCase(right);
            default -> false;
        };
    }

    private static Double number(String text) {
        String cleaned = text.replace(",", "").replace(" ", "");
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
