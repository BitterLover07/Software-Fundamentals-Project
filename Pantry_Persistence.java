package Community_Pantry_Management_System;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NEW in Version 2: save/load service. Reads and writes a plain-text TSV snapshot (UTF-8).
 *
 * File format (fields separated by one TAB; one record per line; see SNAPSHOT_FORMAT.md):
 *   PANTRY_SNAPSHOT <TAB> V2
 *   ITEM    <TAB> itemId <TAB> name <TAB> currentStock
 *   REQUEST <TAB> requestId <TAB> itemId <TAB> quantity <TAB> arrivalNumber <TAB> priority <TAB> status
 *   END     <TAB> itemCount <TAB> requestCount
 *
 * load() reads and checks the WHOLE file and only then returns the records. It never touches the
 * running system, so a bad file cannot change the current state; the caller passes the result to
 * Pantry_Storage.restore(), which is also all-or-nothing.
 */
public final class Pantry_Persistence {
    public static final String HEADER = "PANTRY_SNAPSHOT";
    public static final String VERSION = "V2";
    private static final String SEP = "\t";

    private Pantry_Persistence () { }

    /** The checked contents of a snapshot file. */
    public record Snapshot (List <Item> items, List <Request> requests) { }

    // ---------- save ----------

    public static void save (Pantry_Storage storage, Path file) throws IOException {
        Path temp = file.resolveSibling (file.getFileName () + ".tmp");   // write fully, then replace
        try (BufferedWriter w = Files.newBufferedWriter (temp, StandardCharsets.UTF_8)) {
            w.write (HEADER + SEP + VERSION);
            w.newLine ();
            for (Item item : storage.getItems ()) {
                w.write ("ITEM" + SEP + item.getId () + SEP + item.getName () + SEP + item.getStock ());
                w.newLine ();
            }
            for (Request r : storage.getHistory ()) {
                w.write ("REQUEST" + SEP + r.getId () + SEP + r.getItemId () + SEP + r.getQuantity ()
                        + SEP + r.getArrivalNumber () + SEP + r.getPriority () + SEP + r.getStatus ());
                w.newLine ();
            }
            w.write ("END" + SEP + storage.getItems ().size () + SEP + storage.getHistory ().size ());
            w.newLine ();
        }
        Files.move (temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    // ---------- load ----------

    /**
     * @throws IOException              the file could not be read
     * @throws IllegalArgumentException the file is malformed (message names the line)
     */
    public static Snapshot load (Path file) throws IOException {
        List <String> lines = Files.readAllLines (file, StandardCharsets.UTF_8);
        if (lines.isEmpty ()) {
            throw new IllegalArgumentException ("The file is empty.");
        }
        String[] head = lines.get (0).split (SEP, -1);
        if (head.length != 2 || !head[0].equals (HEADER) || !head[1].equals (VERSION)) {
            throw new IllegalArgumentException ("Line 1: not a " + HEADER + " " + VERSION + " file.");
        }

        List <Item> items = new ArrayList <> ();
        List <Request> requests = new ArrayList <> ();
        Set <String> itemIds = new HashSet <> ();
        Set <String> requestIds = new HashSet <> ();
        Set <Integer> arrivals = new HashSet <> ();
        boolean sawEnd = false;

        for (int n = 1; n < lines.size (); n++) {
            int lineNo = n + 1;
            if (sawEnd) {
                throw new IllegalArgumentException ("Line " + lineNo + ": unexpected data after the END line.");
            }
            String[] f = lines.get (n).split (SEP, -1);
            try {
                switch (f[0]) {
                    case "ITEM" -> {
                        requireFields (f, 4);
                        String id = Validator.validateItemId (f[1]);
                        String name = Validator.validateItemName (f[2]);
                        int stock = Validator.validateStock (f[3]);
                        if (!itemIds.add (id)) {
                            throw new IllegalArgumentException ("duplicate item ID " + id);
                        }
                        items.add (new Item (id, name, stock));
                    }
                    case "REQUEST" -> {
                        requireFields (f, 7);
                        String id = Validator.validateRequestId (f[1]);
                        String itemId = Validator.validateItemId (f[2]);
                        int qty = Validator.validateQuantity (f[3]);
                        int arrival = Validator.validateArrivalNumber (f[4]);
                        int priority = Validator.validatePriority (f[5]);
                        Status status = Validator.validateStatus (f[6]);
                        if (!requestIds.add (id)) {
                            throw new IllegalArgumentException ("duplicate request ID " + id);
                        }
                        if (!arrivals.add (arrival)) {
                            throw new IllegalArgumentException ("duplicate arrival number " + arrival);
                        }
                        requests.add (new Request (id, itemId, qty, arrival, priority, status));
                    }
                    case "END" -> {
                        requireFields (f, 3);
                        int itemCount = parseCount (f[1]);
                        int requestCount = parseCount (f[2]);
                        if (itemCount != items.size () || requestCount != requests.size ()) {
                            throw new IllegalArgumentException ("record counts do not match the data (file truncated or edited)");
                        }
                        sawEnd = true;
                    }
                    default -> throw new IllegalArgumentException ("unknown record type '" + f[0] + "'");
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException ("Line " + lineNo + ": " + e.getMessage ());
            }
        }
        if (!sawEnd) {
            throw new IllegalArgumentException ("The END line is missing (file truncated).");
        }
        for (Request r : requests) {
            if (!itemIds.contains (r.getItemId ())) {
                throw new IllegalArgumentException (
                        "Request " + r.getId () + " refers to unknown item " + r.getItemId () + ".");
            }
        }
        return new Snapshot (items, requests);
    }

    private static void requireFields (String[] f, int expected) {
        if (f.length != expected) {
            throw new IllegalArgumentException ("expected " + expected + " fields but found " + f.length);
        }
    }

    private static int parseCount (String text) {
        if (!text.matches ("[0-9]{1,9}")) {
            throw new IllegalArgumentException ("count must be a whole number");
        }
        return Integer.parseInt (text);
    }
}