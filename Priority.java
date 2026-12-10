package Community_Pantry_Management_System;

/**
 * NEW in Version 2: the three request priorities.
 * A smaller number is served earlier in PRIORITY mode.
 * Requests created in the assignment (Version 1) have no priority, so they receive NORMAL.
 */
public final class Priority {
    public static final int HIGH = 1;
    public static final int NORMAL = 2;
    public static final int LOW = 3;

    private Priority () { }

    public static boolean isValid (int priority) {
        return priority >= HIGH && priority <= LOW;
    }

    public static String label (int priority) {
        return switch (priority) {
            case HIGH   -> "HIGH";
            case NORMAL -> "NORMAL";
            case LOW    -> "LOW";
            default     -> "UNKNOWN";
        };
    }
}