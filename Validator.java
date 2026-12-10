package Community_Pantry_Management_System;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Input and Validation component
 * Every method either returns a clean (trimmed / uppercased / parsed) value
 * or throws IllegalArgumentException with a message that is safe to show to the user
 * Nothing here touches stored data
 *
 * Version 2 changes (see CHANGELOG.md):
 *  - FIX  D1: whole numbers must be ASCII digits only (rejects "+5" and non-ASCII digits)
 *  - FIX  D3: IDs are upper-cased with Locale.ROOT (no dependence on the computer's language)
 *  - NEW  validatePriority, validateArrivalNumber, validateStatus, validateMode
 *  - NEW  item names may not contain control characters (a tab would break the TSV snapshot)
 */

public final class Validator {
    private static final Pattern ITEM_ID      = Pattern.compile ("[A-Z][0-9]{3}");
    private static final Pattern REQUEST_ID   = Pattern.compile ("Q[0-9]{3}");
    private static final Pattern WHOLE_NUMBER = Pattern.compile ("-?[0-9]+");   // ASCII digits only

    public static final int MIN_NAME_LENGTH = 1;
    public static final int MAX_NAME_LENGTH = 40;
    public static final int MIN_STOCK = 0;
    public static final int MAX_STOCK = 1000;
    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 1000;

    private Validator () { }

    public static String validateItemId (String raw) {
        String id = clean (raw).toUpperCase (Locale.ROOT);
        if (!ITEM_ID.matcher (id).matches ()) {
            throw new IllegalArgumentException (
                    "Item ID must be one letter followed by three digits (e.g. R001).");
        }
        return id;
    }

    public static String validateRequestId (String raw) {
        String id = clean (raw).toUpperCase (Locale.ROOT);
        if (!REQUEST_ID.matcher (id).matches ()) {
            throw new IllegalArgumentException (
                    "Request ID must be the letter Q followed by three digits (e.g. Q001).");
        }
        return id;
    }

    public static String validateItemName (String raw) {
        String name = clean (raw);
        if (name.length () < MIN_NAME_LENGTH || name.length () > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException (
                    "Item name must be " + MIN_NAME_LENGTH + "-" + MAX_NAME_LENGTH + " characters after trimming.");
        }
        if (name.chars ().anyMatch (Character::isISOControl)) {
            throw new IllegalArgumentException ("Item name must not contain control characters such as a tab.");
        }
        return name;
    }

    public static int validateStock (String raw) {
        return parseInRange (raw, MIN_STOCK, MAX_STOCK, "Initial stock");
    }

    public static int validateQuantity (String raw) {
        return parseInRange (raw, MIN_QUANTITY, MAX_QUANTITY, "Quantity");
    }

    // Low-stock threshold: any non-negative whole number (0 is allowed)
    public static int validateThreshold (String raw) {
        int value = parseWholeNumber (clean (raw), "Threshold");
        if (value < 0) {
            throw new IllegalArgumentException ("Threshold must not be negative.");
        }
        return value;
    }

    // NEW: 1 = HIGH, 2 = NORMAL, 3 = LOW
    public static int validatePriority (String raw) {
        int value = parseWholeNumber (clean (raw), "Priority");
        if (!Priority.isValid (value)) {
            throw new IllegalArgumentException ("Priority must be 1 (HIGH), 2 (NORMAL) or 3 (LOW).");
        }
        return value;
    }

    // NEW: arrival numbers are positive integers (used when a snapshot is loaded)
    public static int validateArrivalNumber (String raw) {
        int value = parseWholeNumber (clean (raw), "Arrival number");
        if (value < 1) {
            throw new IllegalArgumentException ("Arrival number must be a positive whole number.");
        }
        return value;
    }

    // NEW: exact status names only (used when a snapshot is loaded)
    public static Status validateStatus (String raw) {
        String text = clean (raw);
        for (Status s : Status.values ()) {
            if (s.name ().equals (text)) {
                return s;
            }
        }
        throw new IllegalArgumentException ("Status must be PENDING, FULFILLED or REJECTED.");
    }

    // NEW: processing mode chosen from the menu: 1 / FIFO or 2 / PRIORITY
    public static Processing_Mode validateMode (String raw) {
        String text = clean (raw).toUpperCase (Locale.ROOT);
        if (text.equals ("1") || text.equals ("FIFO")) {
            return Processing_Mode.FIFO;
        }
        if (text.equals ("2") || text.equals ("PRIORITY")) {
            return Processing_Mode.PRIORITY;
        }
        throw new IllegalArgumentException ("Mode must be 1 (FIFO) or 2 (PRIORITY).");
    }

    private static int parseInRange (String raw, int min, int max, String field) {
        int value = parseWholeNumber (clean (raw), field);
        if (value < min || value > max) {
            throw new IllegalArgumentException (field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    // Rejects text, blanks, decimals such as 2.5, "+5", non-ASCII digits and numbers too large for an int
    private static int parseWholeNumber (String text, String field) {
        if (!WHOLE_NUMBER.matcher (text).matches ()) {
            throw new IllegalArgumentException (field + " must be a whole number.");
        }
        try {
            return Integer.parseInt (text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException (field + " must be a whole number.");
        }
    }

    private static String clean (String raw) {
        return raw == null ? "" : raw.trim ();
    }
}