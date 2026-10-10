package dev.fluffyworld.util;

import java.util.ArrayList;
import java.util.List;

public final class Slots {

    private Slots() {
    }

    public static int inventorySize(int rows) {
        if (rows <= 6) {
            return Math.max(1, rows) * 9;
        }
        int size = rows - (rows % 9);
        return Math.max(9, Math.min(54, size));
    }

    public static List<Integer> parse(String raw, int size) {
        List<Integer> slots = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return slots;
        }
        for (String part : raw.split(";")) {
            String token = part.trim();
            if (token.isEmpty()) {
                continue;
            }
            int dash = token.indexOf('-');
            if (dash > 0) {
                int start = parseInt(token.substring(0, dash));
                int end = parseInt(token.substring(dash + 1));
                if (start > end) {
                    int swap = start;
                    start = end;
                    end = swap;
                }
                for (int slot = start; slot <= end; slot++) {
                    add(slots, slot, size);
                }
            } else {
                add(slots, parseInt(token), size);
            }
        }
        return slots;
    }

    private static void add(List<Integer> slots, int slot, int size) {
        if (slot >= 0 && slot < size && !slots.contains(slot)) {
            slots.add(slot);
        }
    }

    private static int parseInt(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
