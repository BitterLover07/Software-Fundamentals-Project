package Community_Pantry_Management_System;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Main class: console menu for the Community Pantry Management System (Version 2)
 * It only reads input, calls the components and prints; the rules live in the components
 *
 * Version 2 changes (see CHANGELOG.md):
 *  - option 3 asks for a priority; option 4 asks for FIFO or PRIORITY mode for the whole batch
 *  - options 9-12 are new: project dataset, save, load, summary
 *  - IDs are checked straight after they are typed (Version 1 improvement kept)
 *  - the streams are parameters, so the end-to-end test can drive the real menu
 */

public class Pantry_App {
    private static final String DEFAULT_FILE = "pantry_snapshot.tsv";

    private final Scanner in;
    private final PrintStream out;
    private final Pantry_Storage storage = new Pantry_Storage ();
    private final Request_Processor processor = new Request_Processor (storage);
    private final Report_Service reports = new Report_Service (storage);

    public Pantry_App () {
        this (System.in, System.out);
    }

    public Pantry_App (InputStream input, PrintStream output) {
        this.in = new Scanner (input);
        this.out = output;
    }

    public static void main (String [] args) {
        new Pantry_App ().run ();
    }

    public void run () {
        out.println ("=== Community Pantry Management System (Version 2) ===");
        boolean running = true;
        while (running) {
            printMenu ();
            String choice = ask ("Enter choice: ");
            if (choice == null) {                    // input stream closed -> exit safely
                break;
            }
            switch (choice.trim ()) {
                case "1"  -> registerItem ();
                case "2"  -> findItem ();
                case "3"  -> registerRequest ();
                case "4"  -> processPending ();
                case "5"  -> showHistory ();
                case "6"  -> showLowStock ();
                case "7"  -> showAllItems ();
                case "8"  -> loadSampleData ();
                case "9"  -> loadProjectData ();
                case "10" -> saveSnapshot ();
                case "11" -> loadSnapshot ();
                case "12" -> showSummary ();
                case "0"  -> running = false;
                default   -> out.println ("Invalid choice. Please enter 0-12.");
            }
        }
        out.println ("Goodbye. Data not saved to a file has been discarded.");
    }

    private void printMenu () {
        out.println ();
        out.println ("1.  Register item");
        out.println ("2.  Find item");
        out.println ("3.  Register request (with priority)");
        out.println ("4.  Process pending requests (choose FIFO or PRIORITY)");
        out.println ("5.  Display all request statuses / history");
        out.println ("6.  List low-stock items");
        out.println ("7.  Display all items");
        out.println ("8.  Load assignment sample data (Q003 = 7, no Q004, priority 2)");
        out.println ("9.  Load project dataset (Q001-Q004 with priorities)");
        out.println ("10. Save snapshot to file");
        out.println ("11. Load snapshot from file");
        out.println ("12. Show summary (fulfilled / rejected / pending)");
        out.println ("0.  Exit");
    }

    // ---------- menu actions ----------

    private void registerItem () {
        try {
            String id = Validator.validateItemId (ask ("Item ID: "));
            if (storage.hasItem (id)) {                       // report a duplicate straight away
                out.println ("Error: Item ID " + id + " already exists. Nothing was changed.");
                return;
            }
            String name = Validator.validateItemName (ask ("Item name: "));
            int stock = Validator.validateStock (ask ("Initial stock (0-1000): "));
            Item item = storage.registerItem (id, name, stock);
            out.println ("Item registered: " + reports.formatItem (item));
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage () + " Nothing was changed.");
        }
    }

    private void findItem () {
        try {
            String id = Validator.validateItemId (ask ("Item ID to find: "));
            Item item = storage.findItem (id);
            out.println (item == null ? "Item " + id + " not found." : reports.formatItem (item));
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage ());
        }
    }

    private void registerRequest () {
        try {
            String id = Validator.validateRequestId (ask ("Request ID: "));
            if (storage.hasRequest (id)) {
                out.println ("Error: Request ID " + id + " has already been used in this session. Nothing was changed.");
                return;
            }
            String itemId = Validator.validateItemId (ask ("Item ID: "));
            if (!storage.hasItem (itemId)) {
                out.println ("Error: Item ID " + itemId + " does not exist. Nothing was changed.");
                return;
            }
            int qty = Validator.validateQuantity (ask ("Quantity (1-1000): "));
            int priority = Validator.validatePriority (ask ("Priority (1 = HIGH, 2 = NORMAL, 3 = LOW): "));
            Request r = storage.registerRequest (id, itemId, qty, priority);
            out.println ("Request registered: " + reports.formatRequest (r));
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage () + " Nothing was changed.");
        }
    }

    private void processPending () {
        if (!storage.hasPending ()) {
            out.println ("There are no pending requests to process.");
            return;
        }
        Processing_Mode mode;
        try {
            mode = Validator.validateMode (ask ("Mode for this batch (1 = FIFO, 2 = PRIORITY): "));
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage () + " Nothing was processed.");
            return;
        }

        Map <String, Integer> stockBefore = new LinkedHashMap <> ();      // for the before/after report
        for (Item item : storage.getItems ()) {
            stockBefore.put (item.getId (), item.getStock ());
        }

        List <Process_Result> results = processor.processAll (mode);

        out.println ("--- Processing batch in " + mode + " mode ---");
        out.println (reports.formatOrder (processor.getLastOrder ()));
        for (Process_Result p : results) {
            out.println (reports.formatResult (p));
        }
        out.println ("Stock checks made: " + processor.getLastStockChecks ());
        out.println ("--- Item stock before -> after this batch ---");
        for (String line : reports.formatStockChange (stockBefore)) {
            out.println (line);
        }
        out.println (reports.summary ());
        out.println ("All pending requests have been processed.");
    }

    private void showHistory () {
        List <Request> history = storage.getHistory ();
        if (history.isEmpty ()) {
            out.println ("No requests registered yet.");
            return;
        }
        out.println ("--- Request history ---");
        for (Request r : history) {
            out.println (reports.formatRequest (r));
        }
    }

    private void showLowStock () {
        try {
            int threshold = Validator.validateThreshold (ask ("Low-stock threshold (0 or more): "));
            List <Item> low = reports.lowStockItems (threshold);
            out.println ("--- Items with stock <= " + threshold + " ---");
            if (low.isEmpty ()) {
                out.println ("No items at or below this threshold.");
            }
            for (Item item : low) {
                out.println (reports.formatItem (item));
            }
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage ());
        }
    }

    private void showAllItems () {
        if (storage.getItems ().isEmpty ()) {
            out.println ("No items registered yet.");
            return;
        }
        out.println ("--- All items ---");
        for (Item item : storage.getItems ()) {
            out.println (reports.formatItem (item));
        }
    }

    private void showSummary () {
        out.println (reports.summary ());
    }

    // Loads the Version 1 assignment dataset: Q003 = 7, no Q004, every request priority 2 (NORMAL)
    private void loadSampleData () {
        if (storage.hasItem ("R001") || storage.hasItem ("O001")
                || storage.hasRequest ("Q001") || storage.hasRequest ("Q002") || storage.hasRequest ("Q003")) {
            out.println ("Sample data not loaded: some of its IDs already exist. Nothing was changed.");
            return;                                  // all or nothing: check first, then load
        }
        storage.registerItem ("R001", "Rice packs", 10);
        storage.registerItem ("O001", "Oil bottles", 4);
        storage.registerRequest ("Q001", "R001", 3);
        storage.registerRequest ("Q002", "O001", 5);
        storage.registerRequest ("Q003", "R001", 7);
        out.println ("Sample data loaded: 2 items, 3 pending requests (all priority NORMAL).");
    }

    // Loads the project comparison dataset: Q003 = 8 and Q004 added, with priorities
    private void loadProjectData () {
        if (storage.hasItem ("R001") || storage.hasItem ("O001")
                || storage.hasRequest ("Q001") || storage.hasRequest ("Q002")
                || storage.hasRequest ("Q003") || storage.hasRequest ("Q004")) {
            out.println ("Project data not loaded: some of its IDs already exist. Nothing was changed.");
            return;
        }
        storage.registerItem ("R001", "Rice packs", 10);
        storage.registerItem ("O001", "Oil bottles", 4);
        storage.registerRequest ("Q001", "R001", 3, Priority.NORMAL);
        storage.registerRequest ("Q002", "O001", 5, Priority.HIGH);
        storage.registerRequest ("Q003", "R001", 8, Priority.HIGH);
        storage.registerRequest ("Q004", "R001", 2, Priority.LOW);
        out.println ("Project data loaded: 2 items, 4 pending requests.");
    }

    private void saveSnapshot () {
        String name = ask ("File name to save (blank = " + DEFAULT_FILE + "): ");
        Path file = Paths.get (name == null || name.trim ().isEmpty () ? DEFAULT_FILE : name.trim ());
        try {
            Pantry_Persistence.save (storage, file);
            out.println ("Snapshot saved to " + file + " (" + storage.getItems ().size () + " items, "
                    + storage.getHistory ().size () + " requests).");
        } catch (IOException | RuntimeException e) {
            out.println ("Error: could not save the snapshot (" + e.getMessage () + ").");
        }
    }

    private void loadSnapshot () {
        String name = ask ("File name to load (blank = " + DEFAULT_FILE + "): ");
        Path file = Paths.get (name == null || name.trim ().isEmpty () ? DEFAULT_FILE : name.trim ());
        try {
            Pantry_Persistence.Snapshot snapshot = Pantry_Persistence.load (file);   // checks the whole file first
            storage.restore (snapshot.items (), snapshot.requests ());               // then replaces the state
            out.println ("Snapshot loaded: " + snapshot.items ().size () + " items, "
                    + snapshot.requests ().size () + " requests. Next arrival number: "
                    + (storage.getLastArrivalNumber () + 1) + ".");
        } catch (IOException e) {
            out.println ("Error: could not read the file (" + e.getMessage () + "). Current data was not changed.");
        } catch (IllegalArgumentException e) {
            out.println ("Error: " + e.getMessage () + " Current data was not changed.");
        }
    }

    // ---------- input helper ----------

    // Prompts and returns the typed line, or null when there is no more input
    private String ask (String prompt) {
        out.print (prompt);
        return in.hasNextLine () ? in.nextLine () : null;
    }
}