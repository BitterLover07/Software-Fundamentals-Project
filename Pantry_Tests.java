package Community_Pantry_Management_System;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Regression and system tests for Version 2. Plain Java (no JUnit needed): run this class's main method.
 * Every check prints PASS or FAIL; the exit code is 1 if any check fails.
 *
 * Groups: T1-T2 assignment regression | T3-T4 project dataset | T5-T7 sorting | T8 invalid input
 *         T9 duplicates | T10 repeated processing | T11 file round-trip | T12 bad-file rejection
 *         T13 end-to-end | T14 boundaries | T15 reports | T16 mode per batch | N1-N2 non-functional
 */
public class Pantry_Tests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main (String [] args) throws Exception {
        t1AssignmentRegressionFifo ();
        t2AssignmentRegressionPriority ();
        t3ProjectDatasetFifo ();
        t4ProjectDatasetPriority ();
        t5SortPriorityAndTies ();
        t6SortEmptyAndOneElement ();
        t7SortAgainstLibraryOracle ();
        t8InvalidInputs ();
        t9DuplicatesAndUnknown ();
        t10RepeatedProcessing ();
        t11FileRoundTrip ();
        t12BadFileRejection ();
        t13EndToEnd ();
        t14Boundaries ();
        t15Reports ();
        t16ModePerBatch ();
        n1SortingPerformance ();
        n2PersistencePerformance ();

        System.out.println ();
        System.out.println ("=== RESULT: " + passed + " passed, " + failed + " failed ===");
        if (failed > 0) {
            System.exit (1);
        }
    }

    // ---------- tiny test helpers ----------

    private static void check (String name, boolean ok) {
        if (ok) { passed++; } else { failed++; }
        System.out.println ((ok ? "  PASS  " : "  FAIL  ") + name);
    }

    private static void section (String title) {
        System.out.println ();
        System.out.println (title);
    }

    private static boolean rejects (Runnable action) {
        try {
            action.run ();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static Pantry_Storage assignmentData () {          // Version 1 dataset: Q003 = 7, no Q004
        Pantry_Storage s = new Pantry_Storage ();
        s.registerItem ("R001", "Rice packs", 10);
        s.registerItem ("O001", "Oil bottles", 4);
        s.registerRequest ("Q001", "R001", 3);                   // Version 1 signature: default priority 2
        s.registerRequest ("Q002", "O001", 5);
        s.registerRequest ("Q003", "R001", 7);
        return s;
    }

    private static Pantry_Storage projectData () {             // project dataset: Q003 = 8, Q004 added
        Pantry_Storage s = new Pantry_Storage ();
        s.registerItem ("R001", "Rice packs", 10);
        s.registerItem ("O001", "Oil bottles", 4);
        s.registerRequest ("Q001", "R001", 3, Priority.NORMAL);
        s.registerRequest ("Q002", "O001", 5, Priority.HIGH);
        s.registerRequest ("Q003", "R001", 8, Priority.HIGH);
        s.registerRequest ("Q004", "R001", 2, Priority.LOW);
        return s;
    }

    private static Status statusOf (Pantry_Storage s, String id) {
        for (Request r : s.getHistory ()) {
            if (r.getId ().equals (id)) {
                return r.getStatus ();
            }
        }
        return null;
    }

    private static String ids (List <Request> list) {
        StringBuilder sb = new StringBuilder ();
        for (Request r : list) {
            sb.append (r.getId ()).append (' ');
        }
        return sb.toString ().trim ();
    }

    // a text picture of the whole state, used to prove "nothing changed"
    private static String describe (Pantry_Storage s) {
        Report_Service rep = new Report_Service (s);
        StringBuilder sb = new StringBuilder ();
        for (Item i : s.getItems ()) { sb.append (rep.formatItem (i)).append ('\n'); }
        for (Request r : s.getHistory ()) { sb.append (rep.formatRequest (r)).append ('\n'); }
        return sb.append ("last=").append (s.getLastArrivalNumber ()).append (" pending=").append (s.pendingCount ()).toString ();
    }

    // ---------- T1-T2 assignment regression ----------

    private static void t1AssignmentRegressionFifo () {
        section ("T1  Assignment regression, FIFO (Q003 = 7, no Q004, default priority 2)");
        Pantry_Storage s = assignmentData ();
        Request_Processor p = new Request_Processor (s);
        List <Process_Result> res = p.processAll (Processing_Mode.FIFO);
        check ("order is Q001 Q002 Q003", ids (p.getLastOrder ()).equals ("Q001 Q002 Q003"));
        check ("Q001 FULFILLED, stock 10 -> 7", statusOf (s, "Q001") == Status.FULFILLED
                && res.get (0).stockBefore () == 10 && res.get (0).stockAfter () == 7);
        check ("Q002 REJECTED, stock 4 -> 4", statusOf (s, "Q002") == Status.REJECTED
                && res.get (1).stockBefore () == 4 && res.get (1).stockAfter () == 4);
        check ("Q003 FULFILLED, stock 7 -> 0", statusOf (s, "Q003") == Status.FULFILLED
                && res.get (2).stockBefore () == 7 && res.get (2).stockAfter () == 0);
        check ("final stock R001 = 0, O001 = 4", s.findItem ("R001").getStock () == 0 && s.findItem ("O001").getStock () == 4);
        check ("low-stock report (threshold 2) lists only R001",
                new Report_Service (s).lowStockItems (2).size () == 1
                && new Report_Service (s).lowStockItems (2).get (0).getId ().equals ("R001"));
        check ("Version 1 method processAllPending() still works (second run: nothing to do)",
                p.processAllPending ().isEmpty ());
    }

    private static void t2AssignmentRegressionPriority () {
        section ("T2  Assignment regression, PRIORITY mode (all priority 2 keeps arrival order)");
        Pantry_Storage s = assignmentData ();
        Request_Processor p = new Request_Processor (s);
        p.processAll (Processing_Mode.PRIORITY);
        check ("order is still Q001 Q002 Q003", ids (p.getLastOrder ()).equals ("Q001 Q002 Q003"));
        check ("same statuses as FIFO", statusOf (s, "Q001") == Status.FULFILLED
                && statusOf (s, "Q002") == Status.REJECTED && statusOf (s, "Q003") == Status.FULFILLED);
        check ("same final stock R001 = 0, O001 = 4", s.findItem ("R001").getStock () == 0 && s.findItem ("O001").getStock () == 4);
        check ("all earlier requests have default priority 2",
                s.getHistory ().stream ().allMatch (r -> r.getPriority () == Priority.NORMAL));
    }

    // ---------- T3-T4 project dataset ----------

    private static void t3ProjectDatasetFifo () {
        section ("T3  Project dataset, fresh run, FIFO");
        Pantry_Storage s = projectData ();
        Request_Processor p = new Request_Processor (s);
        p.processAll (Processing_Mode.FIFO);
        check ("order Q001 Q002 Q003 Q004", ids (p.getLastOrder ()).equals ("Q001 Q002 Q003 Q004"));
        check ("Q001 F, Q002 R, Q003 R, Q004 F", statusOf (s, "Q001") == Status.FULFILLED && statusOf (s, "Q002") == Status.REJECTED
                && statusOf (s, "Q003") == Status.REJECTED && statusOf (s, "Q004") == Status.FULFILLED);
        check ("final stock R001 = 5, O001 = 4", s.findItem ("R001").getStock () == 5 && s.findItem ("O001").getStock () == 4);
        check ("4 stock checks", p.getLastStockChecks () == 4);
    }

    private static void t4ProjectDatasetPriority () {
        section ("T4  Project dataset, fresh run, PRIORITY");
        Pantry_Storage s = projectData ();
        Request_Processor p = new Request_Processor (s);
        p.processAll (Processing_Mode.PRIORITY);
        check ("order Q002 Q003 Q001 Q004", ids (p.getLastOrder ()).equals ("Q002 Q003 Q001 Q004"));
        check ("Q001 R, Q002 R, Q003 F, Q004 F", statusOf (s, "Q001") == Status.REJECTED && statusOf (s, "Q002") == Status.REJECTED
                && statusOf (s, "Q003") == Status.FULFILLED && statusOf (s, "Q004") == Status.FULFILLED);
        check ("final stock R001 = 0, O001 = 4", s.findItem ("R001").getStock () == 0 && s.findItem ("O001").getStock () == 4);
        check ("4 stock checks", p.getLastStockChecks () == 4);
        check ("sorting made at most 5 comparisons for 4 requests", p.getLastSortComparisons () > 0 && p.getLastSortComparisons () <= 5);
    }

    // ---------- T5-T7 sorting ----------

    private static void t5SortPriorityAndTies () {
        section ("T5  Merge sort: priority first, then arrival number (ties keep arrival order)");
        List <Request> in = new ArrayList <> ();
        in.add (new Request ("Q001", "R001", 1, 1, Priority.LOW));
        in.add (new Request ("Q002", "R001", 1, 2, Priority.NORMAL));
        in.add (new Request ("Q003", "R001", 1, 3, Priority.HIGH));
        in.add (new Request ("Q004", "R001", 1, 4, Priority.NORMAL));
        in.add (new Request ("Q005", "R001", 1, 5, Priority.HIGH));
        in.add (new Request ("Q006", "R001", 1, 6, Priority.LOW));
        String before = ids (in);
        Request_Sorter sorter = new Request_Sorter ();
        List <Request> out = sorter.sortByPriorityThenArrival (in);
        check ("sorted order Q003 Q005 Q002 Q004 Q001 Q006", ids (out).equals ("Q003 Q005 Q002 Q004 Q001 Q006"));
        check ("input list is not modified", ids (in).equals (before));
        check ("recursion happened (more than one call)", sorter.getRecursiveCalls () > 1);

        List <Request> same = new ArrayList <> ();                       // all equal priority -> pure arrival order
        same.add (new Request ("Q009", "R001", 1, 9, Priority.NORMAL));
        same.add (new Request ("Q007", "R001", 1, 7, Priority.NORMAL));
        same.add (new Request ("Q008", "R001", 1, 8, Priority.NORMAL));
        check ("equal priorities sort by arrival number", ids (sorter.sortByPriorityThenArrival (same)).equals ("Q007 Q008 Q009"));
    }

    private static void t6SortEmptyAndOneElement () {
        section ("T6  Merge sort: empty list, one element, null");
        Request_Sorter sorter = new Request_Sorter ();
        check ("empty list gives empty list", sorter.sortByPriorityThenArrival (new ArrayList <> ()).isEmpty ());
        List <Request> one = new ArrayList <> ();
        one.add (new Request ("Q001", "R001", 1, 1, Priority.LOW));
        check ("one element stays one element", ids (sorter.sortByPriorityThenArrival (one)).equals ("Q001"));
        check ("one element needs 0 comparisons", sorter.getComparisons () == 0);
        check ("null list is refused", rejects (() -> new Request_Sorter ().sortByPriorityThenArrival (null)));
        Pantry_Storage empty = new Pantry_Storage ();
        check ("processing an empty system does nothing",
                new Request_Processor (empty).processAll (Processing_Mode.PRIORITY).isEmpty ());
    }

    private static void t7SortAgainstLibraryOracle () {
        section ("T7  Merge sort checked against Java's sort on 300 random lists (test oracle only)");
        Random rnd = new Random (12345);
        boolean allMatch = true;
        for (int trial = 0; trial < 300; trial++) {
            int n = rnd.nextInt (40);
            List <Request> list = new ArrayList <> ();
            List <Integer> arrivals = new ArrayList <> ();
            for (int a = 1; a <= n; a++) { arrivals.add (a); }
            java.util.Collections.shuffle (arrivals, rnd);
            for (int k = 0; k < n; k++) {
                list.add (new Request ("Q" + k, "R001", 1, arrivals.get (k), 1 + rnd.nextInt (3)));
            }
            List <Request> expected = new ArrayList <> (list);
            expected.sort (Comparator.comparingInt (Request::getPriority).thenComparingInt (Request::getArrivalNumber));
            List <Request> actual = new Request_Sorter ().sortByPriorityThenArrival (list);
            if (!ids (expected).equals (ids (actual))) {
                allMatch = false;
            }
        }
        check ("all 300 random lists sorted identically to the oracle", allMatch);
    }

    // ---------- T8 invalid inputs ----------

    private static void t8InvalidInputs () {
        section ("T8  Invalid inputs (includes the three Version 1 defects)");
        check ("quantity \"+5\" rejected (defect 1)", rejects (() -> Validator.validateQuantity ("+5")));
        check ("full-width digit quantity rejected (defect 1)", rejects (() -> Validator.validateQuantity ("\uFF15")));
        check ("Arabic-Indic digit quantity rejected (defect 1)", rejects (() -> Validator.validateQuantity ("\u0665")));
        check ("\" 5 \" is trimmed and accepted", Validator.validateQuantity (" 5 ") == 5);
        check ("abc, 2.5 and blank rejected",
                rejects (() -> Validator.validateQuantity ("abc")) && rejects (() -> Validator.validateQuantity ("2.5"))
                && rejects (() -> Validator.validateQuantity ("")) && rejects (() -> Validator.validateQuantity (null)));
        check ("number too large for int rejected", rejects (() -> Validator.validateQuantity ("99999999999")));
        check ("quantity 0 and 1001 rejected, 1 and 1000 accepted",
                rejects (() -> Validator.validateQuantity ("0")) && rejects (() -> Validator.validateQuantity ("1001"))
                && Validator.validateQuantity ("1") == 1 && Validator.validateQuantity ("1000") == 1000);
        check ("stock -1 and 1001 rejected, 0 and 1000 accepted",
                rejects (() -> Validator.validateStock ("-1")) && rejects (() -> Validator.validateStock ("1001"))
                && Validator.validateStock ("0") == 0 && Validator.validateStock ("1000") == 1000);
        check ("priority 0, 4, x, 1.5 rejected; 1, 2, 3 accepted",
                rejects (() -> Validator.validatePriority ("0")) && rejects (() -> Validator.validatePriority ("4"))
                && rejects (() -> Validator.validatePriority ("x")) && rejects (() -> Validator.validatePriority ("1.5"))
                && Validator.validatePriority ("1") == 1 && Validator.validatePriority ("3") == 3);
        check ("threshold -3 rejected, 0 accepted", rejects (() -> Validator.validateThreshold ("-3")) && Validator.validateThreshold ("0") == 0);
        check ("bad IDs rejected", rejects (() -> Validator.validateItemId ("R01")) && rejects (() -> Validator.validateItemId ("1001"))
                && rejects (() -> Validator.validateRequestId ("R001")) && rejects (() -> Validator.validateRequestId ("Q1")));
        check ("IDs are trimmed and upper-cased", Validator.validateItemId (" r001 ").equals ("R001")
                && Validator.validateRequestId (" q007").equals ("Q007"));
        check ("item name: empty, 41 chars and tab rejected; 40 chars accepted",
                rejects (() -> Validator.validateItemName ("   ")) && rejects (() -> Validator.validateItemName ("x".repeat (41)))
                && rejects (() -> Validator.validateItemName ("a\tb")) && Validator.validateItemName ("x".repeat (40)).length () == 40);
        check ("mode: 1/2/FIFO/priority accepted, 3 and blank rejected",
                Validator.validateMode ("1") == Processing_Mode.FIFO && Validator.validateMode (" priority ") == Processing_Mode.PRIORITY
                && rejects (() -> Validator.validateMode ("3")) && rejects (() -> Validator.validateMode ("")));
        Locale saved = Locale.getDefault ();
        try {
            Locale.setDefault (Locale.forLanguageTag ("tr-TR"));
            check ("\"i001\" becomes I001 under the Turkish locale (defect 3)", Validator.validateItemId ("i001").equals ("I001"));
        } finally {
            Locale.setDefault (saved);
        }
    }

    // ---------- T9 duplicates ----------

    private static void t9DuplicatesAndUnknown () {
        section ("T9  Duplicate and unknown IDs change nothing");
        Pantry_Storage s = assignmentData ();
        String before = describe (s);
        check ("duplicate item ID refused", rejects (() -> s.registerItem ("R001", "Other", 1)));
        check ("duplicate request ID refused", rejects (() -> s.registerRequest ("Q001", "R001", 1, 2)));
        check ("unknown item refused", rejects (() -> s.registerRequest ("Q009", "X999", 1, 2)));
        check ("invalid priority refused by storage", rejects (() -> s.registerRequest ("Q009", "R001", 1, 7)));
        check ("state and arrival counter unchanged", describe (s).equals (before));
        new Request_Processor (s).processAll (Processing_Mode.FIFO);
        check ("processed request ID cannot be reused", rejects (() -> s.registerRequest ("Q001", "R001", 1, 2)));
        check ("hasItem / hasRequest report correctly", s.hasItem ("R001") && !s.hasItem ("X999") && s.hasRequest ("Q003") && !s.hasRequest ("Q777"));
    }

    // ---------- T10 repeated processing ----------

    private static void t10RepeatedProcessing () {
        section ("T10 Repeated processing never issues stock twice");
        for (Processing_Mode mode : Processing_Mode.values ()) {
            Pantry_Storage s = projectData ();
            Request_Processor p = new Request_Processor (s);
            p.processAll (mode);
            String after = describe (s);
            check (mode + ": second run processes nothing", p.processAll (mode).isEmpty ());
            check (mode + ": the other mode also finds nothing", p.processAll (mode == Processing_Mode.FIFO ? Processing_Mode.PRIORITY : Processing_Mode.FIFO).isEmpty ());
            check (mode + ": stock and statuses unchanged", describe (s).equals (after));
        }
        Pantry_Storage s = projectData ();
        new Request_Processor (s).processAll (Processing_Mode.FIFO);
        check ("a REJECTED request is not retried automatically", statusOf (s, "Q003") == Status.REJECTED && s.pendingCount () == 0);

        // only PENDING requests may be processed: a queued request that is already FULFILLED must not issue stock again
        for (Processing_Mode mode : Processing_Mode.values ()) {
            Pantry_Storage g = new Pantry_Storage ();
            g.registerItem ("R001", "Rice", 10);
            g.registerRequest ("Q001", "R001", 4, Priority.NORMAL);
            g.registerRequest ("Q002", "R001", 1, Priority.NORMAL);
            g.getHistory ().get (0).setStatus (Status.FULFILLED);        // simulate a request that was already issued
            List <Process_Result> res = new Request_Processor (g).processAll (mode);
            check (mode + ": an already FULFILLED request in the queue is skipped, stock issued once only",
                    res.size () == 1 && g.findItem ("R001").getStock () == 9 && statusOf (g, "Q001") == Status.FULFILLED);
        }
    }

    // ---------- T11 file round-trip ----------

    private static void t11FileRoundTrip () throws IOException {
        section ("T11 Save / load round-trip");
        Path file = Files.createTempFile ("pantry_test", ".tsv");
        try {
            Pantry_Storage s = projectData ();
            new Request_Processor (s).processAll (Processing_Mode.PRIORITY);
            Pantry_Persistence.save (s, file);
            String savedState = describe (s);

            Pantry_Storage restarted = new Pantry_Storage ();                // simulates a restart
            Pantry_Persistence.Snapshot snap = Pantry_Persistence.load (file);
            restarted.restore (snap.items (), snap.requests ());
            check ("loaded state equals saved state (items, requests, priorities, statuses)", describe (restarted).equals (savedState));
            check ("stock was not deducted again on load", restarted.findItem ("R001").getStock () == 0 && restarted.findItem ("O001").getStock () == 4);
            check ("nothing is pending after load", restarted.pendingCount () == 0);
            Request_Processor p = new Request_Processor (restarted);
            check ("processing again changes nothing", p.processAll (Processing_Mode.PRIORITY).isEmpty () && describe (restarted).equals (savedState));
            check ("next arrival number = largest stored + 1", restarted.getLastArrivalNumber () == 4);
            check ("a saved request ID cannot be reused", rejects (() -> restarted.registerRequest ("Q002", "O001", 1, 2)));
            Request fresh = restarted.registerRequest ("Q005", "O001", 1, Priority.HIGH);
            check ("a new request gets arrival number 5", fresh.getArrivalNumber () == 5);

            // a snapshot that still has PENDING requests: the queue must be rebuilt in arrival order
            Pantry_Storage t = projectData ();
            Pantry_Persistence.save (t, file);
            Pantry_Storage t2 = new Pantry_Storage ();
            Pantry_Persistence.Snapshot snap2 = Pantry_Persistence.load (file);
            t2.restore (snap2.items (), snap2.requests ());
            check ("pending requests survive the round-trip", t2.pendingCount () == 4 && describe (t2).equals (describe (t)));
            Request_Processor p2 = new Request_Processor (t2);
            p2.processAll (Processing_Mode.FIFO);
            check ("loaded pending batch processes in arrival order", ids (p2.getLastOrder ()).equals ("Q001 Q002 Q003 Q004"));
            check ("item names with spaces and punctuation round-trip", roundTripName ("Rice, 5kg \"premium\" - packs"));
        } finally {
            Files.deleteIfExists (file);
        }
    }

    private static boolean roundTripName (String name) throws IOException {
        Path f = Files.createTempFile ("pantry_name", ".tsv");
        try {
            Pantry_Storage s = new Pantry_Storage ();
            s.registerItem ("R001", Validator.validateItemName (name), 3);
            Pantry_Persistence.save (s, f);
            Pantry_Persistence.Snapshot snap = Pantry_Persistence.load (f);
            return snap.items ().get (0).getName ().equals (name);
        } finally {
            Files.deleteIfExists (f);
        }
    }

    // ---------- T12 bad-file rejection ----------

    private static final String GOOD =
            "PANTRY_SNAPSHOT\tV2\n"
          + "ITEM\tR001\tRice packs\t5\n"
          + "ITEM\tO001\tOil bottles\t4\n"
          + "REQUEST\tQ001\tR001\t3\t1\t2\tFULFILLED\n"
          + "REQUEST\tQ002\tO001\t5\t2\t1\tPENDING\n"
          + "END\t2\t2\n";

    private static void t12BadFileRejection () throws IOException {
        section ("T12 Bad files are rejected and the current state stays unchanged");
        Path file = Files.createTempFile ("pantry_bad", ".tsv");
        try {
            Files.writeString (file, GOOD, StandardCharsets.UTF_8);
            check ("control: the valid sample file loads", loads (file));

            String[][] bad = {
                {"empty file", ""},
                {"missing header", GOOD.substring (GOOD.indexOf ('\n') + 1)},
                {"wrong version", GOOD.replace ("V2", "V1")},
                {"missing END line", GOOD.replace ("END\t2\t2\n", "")},
                {"END counts do not match", GOOD.replace ("END\t2\t2", "END\t2\t3")},
                {"extra field on a request", GOOD.replace ("PENDING", "PENDING\textra")},
                {"too few fields on an item", GOOD.replace ("ITEM\tR001\tRice packs\t5", "ITEM\tR001\tRice packs")},
                {"unknown record type", GOOD.replace ("END\t2\t2", "BOGUS\tx\nEND\t2\t2")},
                {"blank line in the data", GOOD.replace ("ITEM\tO001", "\nITEM\tO001")},
                {"data after END", GOOD + "ITEM\tR002\tTea\t1\n"},
                {"invalid item ID", GOOD.replace ("ITEM\tR001", "ITEM\tR1")},
                {"duplicate item ID", GOOD.replace ("ITEM\tO001\tOil bottles\t4", "ITEM\tR001\tOil bottles\t4")},
                {"duplicate request ID", GOOD.replace ("REQUEST\tQ002", "REQUEST\tQ001")},
                {"duplicate arrival number", GOOD.replace ("O001\t5\t2\t1", "O001\t5\t1\t1")},
                {"request refers to unknown item", GOOD.replace ("Q002\tO001", "Q002\tX999")},
                {"negative stock", GOOD.replace ("Rice packs\t5", "Rice packs\t-1")},
                {"stock above 1000", GOOD.replace ("Rice packs\t5", "Rice packs\t1001")},
                {"quantity 0", GOOD.replace ("R001\t3\t1", "R001\t0\t1")},
                {"quantity not a number", GOOD.replace ("R001\t3\t1", "R001\tabc\t1")},
                {"quantity +3", GOOD.replace ("R001\t3\t1", "R001\t+3\t1")},
                {"arrival number 0", GOOD.replace ("R001\t3\t1", "R001\t3\t0")},
                {"priority 4", GOOD.replace ("O001\t5\t2\t1", "O001\t5\t2\t4")},
                {"status in lower case", GOOD.replace ("PENDING", "pending")},
                {"unknown status", GOOD.replace ("PENDING", "DONE")},
            };
            for (String[] c : bad) {
                Files.writeString (file, c[1], StandardCharsets.UTF_8);
                boolean refused;
                try {
                    Pantry_Persistence.load (file);
                    refused = false;
                } catch (IllegalArgumentException e) {
                    refused = true;
                }
                check ("rejected: " + c[0], refused);
            }

            Files.write (file, new byte[] {(byte) 0xFF, (byte) 0xFE, (byte) 0xFD});   // not valid UTF-8
            boolean unreadable = false;
            try { Pantry_Persistence.load (file); } catch (IOException | IllegalArgumentException e) { unreadable = true; }
            check ("rejected: file that is not valid UTF-8 text", unreadable);
            boolean missing = false;
            try { Pantry_Persistence.load (file.resolveSibling ("does_not_exist.tsv")); } catch (IOException e) { missing = true; }
            check ("rejected: file that does not exist", missing);

            // failed load must leave the running state exactly as it was
            Pantry_Storage s = projectData ();
            new Request_Processor (s).processAll (Processing_Mode.PRIORITY);
            String before = describe (s);
            Files.writeString (file, GOOD.replace ("PENDING", "DONE"), StandardCharsets.UTF_8);
            try {
                Pantry_Persistence.Snapshot snap = Pantry_Persistence.load (file);
                s.restore (snap.items (), snap.requests ());
            } catch (IllegalArgumentException e) {
                // expected
            }
            check ("failed load leaves current items, requests, stock and arrival counter unchanged", describe (s).equals (before));

            // restore() itself is also all-or-nothing
            List <Item> items = new ArrayList <> ();
            items.add (new Item ("R001", "Rice", 1));
            List <Request> reqs = new ArrayList <> ();
            reqs.add (new Request ("Q001", "Z999", 1, 1));
            check ("restore() with an unknown item reference is refused", rejects (() -> s.restore (items, reqs)));
            check ("... and changes nothing", describe (s).equals (before));
        } finally {
            Files.deleteIfExists (file);
        }
    }

    private static boolean loads (Path file) {
        try {
            Pantry_Persistence.load (file);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    // ---------- T13 end-to-end ----------

    private static String runApp (String script) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream ();
        PrintStream out = new PrintStream (bytes, true, StandardCharsets.UTF_8);
        new Pantry_App (new ByteArrayInputStream (script.getBytes (StandardCharsets.UTF_8)), out).run ();
        return bytes.toString (StandardCharsets.UTF_8);
    }

    private static void t13EndToEnd () throws IOException {
        section ("T13 End-to-end through the real menu: load data, process, save, restart, load, process again");
        Path file = Files.createTempFile ("pantry_e2e", ".tsv");
        try {
            String first = runApp ("9\n4\n2\n12\n10\n" + file + "\n0\n");
            check ("project data loaded", first.contains ("Project data loaded: 2 items, 4 pending requests."));
            check ("PRIORITY order shown", first.contains ("Processing order: Q002 -> Q003 -> Q001 -> Q004"));
            check ("Q003 fulfilled and Q001 rejected", first.contains ("Q003 (R001 x8, priority 1) -> FULFILLED")
                    && first.contains ("Q001 (R001 x3, priority 2) -> REJECTED"));
            check ("stock before/after shown (R001 10 -> 0)", first.contains ("stock 10 -> 0"));
            check ("summary shows 2 fulfilled, 2 rejected, 0 pending", first.contains ("FULFILLED 2, REJECTED 2, PENDING 0"));
            check ("snapshot saved", first.contains ("Snapshot saved to") && Files.size (file) > 0);

            String second = runApp ("11\n" + file + "\n4\n5\n7\n12\n0\n");           // a new Pantry_App = a restart
            check ("snapshot loaded, next arrival number is 5", second.contains ("Snapshot loaded: 2 items, 4 requests. Next arrival number: 5."));
            check ("processing again: nothing to process", second.contains ("There are no pending requests to process."));
            check ("statuses restored in history", second.contains ("Q003   Item: R001   Qty: 8     Priority: 1 HIGH   FULFILLED"));
            check ("stock restored, not deducted twice (R001 = 0)", second.contains ("Rice packs                Stock: 0"));
            check ("summary unchanged after restart", second.contains ("FULFILLED 2, REJECTED 2, PENDING 0"));

            String third = runApp ("3\nQ001\nR001\n5\n2\n3\nq001\n0\n");              // register + duplicate ID straight away
            check ("menu reports an unknown item immediately", third.contains ("Item ID R001 does not exist."));

            String bad = runApp ("9\n11\n" + file.resolveSibling ("nope.tsv") + "\n7\n0\n");
            check ("loading a missing file keeps current data", bad.contains ("Current data was not changed.") && bad.contains ("Stock: 10"));

            Files.writeString (file, GOOD.replace ("PENDING", "DONE"), StandardCharsets.UTF_8);
            String bad2 = runApp ("9\n11\n" + file + "\n5\n0\n");
            check ("loading a corrupt file keeps current data", bad2.contains ("Status must be PENDING, FULFILLED or REJECTED.")
                    && bad2.contains ("Current data was not changed.") && bad2.contains ("Q004"));

            String invalid = runApp ("abc\n99\n\n3\nQ001\nR001\nx\n0\n");
            check ("invalid menu choices are reported and the program carries on",
                    invalid.contains ("Invalid choice. Please enter 0-12.") && invalid.contains ("Goodbye"));
            check ("a bad quantity in request registration changes nothing",
                    invalid.contains ("Item ID R001 does not exist."));
            String mode = runApp ("8\n4\n7\n4\nx\n12\n0\n");
            check ("an invalid mode leaves every request pending", mode.contains ("Nothing was processed.") && mode.contains ("PENDING 3"));
        } finally {
            Files.deleteIfExists (file);
        }
    }

    // ---------- T14 boundaries ----------

    private static void t14Boundaries () {
        section ("T14 Stock boundaries: exact match, one short, zero stock, no partial issue");
        Pantry_Storage s = new Pantry_Storage ();
        s.registerItem ("R001", "Rice", 7);
        s.registerItem ("O001", "Oil", 4);
        s.registerItem ("Z001", "Empty", 0);
        s.registerRequest ("Q001", "R001", 7, Priority.NORMAL);   // exact
        s.registerRequest ("Q002", "O001", 5, Priority.NORMAL);   // one short
        s.registerRequest ("Q003", "Z001", 1, Priority.NORMAL);   // zero stock
        new Request_Processor (s).processAll (Processing_Mode.FIFO);
        check ("exact stock is fulfilled, stock becomes 0", statusOf (s, "Q001") == Status.FULFILLED && s.findItem ("R001").getStock () == 0);
        check ("one short is rejected, stock stays 4 (no partial issue)", statusOf (s, "Q002") == Status.REJECTED && s.findItem ("O001").getStock () == 4);
        check ("request against zero stock is rejected", statusOf (s, "Q003") == Status.REJECTED && s.findItem ("Z001").getStock () == 0);
        check ("stock can never be reduced below zero", rejectsState (() -> s.findItem ("O001").reduceStock (5)));
    }

    private static boolean rejectsState (Runnable r) {
        try { r.run (); return false; } catch (IllegalStateException e) { return true; }
    }

    // ---------- T15 reports ----------

    private static void t15Reports () {
        section ("T15 Reports: low stock, summary, request lines");
        Pantry_Storage s = projectData ();
        Report_Service rep = new Report_Service (s);
        check ("summary before processing: PENDING 4", rep.summary ().contains ("FULFILLED 0, REJECTED 0, PENDING 4 (total 4 requests)"));
        new Request_Processor (s).processAll (Processing_Mode.FIFO);
        check ("summary after FIFO: 2 / 2 / 0", rep.summary ().contains ("FULFILLED 2, REJECTED 2, PENDING 0"));
        check ("low stock threshold 4 is inclusive (O001 = 4 listed, R001 = 5 not)",
                rep.lowStockItems (4).size () == 1 && rep.lowStockItems (4).get (0).getId ().equals ("O001"));
        check ("threshold 0 lists nothing here", rep.lowStockItems (0).isEmpty ());
        check ("request line shows priority", rep.formatRequest (s.getHistory ().get (1)).contains ("Priority: 1 HIGH"));
    }

    // ---------- T16 mode is chosen per batch ----------

    private static void t16ModePerBatch () {
        section ("T16 The mode applies to the whole batch; later batches may use the other mode");
        Pantry_Storage s = new Pantry_Storage ();
        s.registerItem ("R001", "Rice", 100);
        s.registerRequest ("Q001", "R001", 1, Priority.LOW);
        s.registerRequest ("Q002", "R001", 1, Priority.HIGH);
        Request_Processor p = new Request_Processor (s);
        p.processAll (Processing_Mode.FIFO);
        check ("batch 1 (FIFO) ignores priority: Q001 then Q002", ids (p.getLastOrder ()).equals ("Q001 Q002"));
        s.registerRequest ("Q003", "R001", 1, Priority.LOW);
        s.registerRequest ("Q004", "R001", 1, Priority.HIGH);
        p.processAll (Processing_Mode.PRIORITY);
        check ("batch 2 (PRIORITY) puts HIGH first: Q004 then Q003", ids (p.getLastOrder ()).equals ("Q004 Q003"));
        check ("earlier processed requests were not included in batch 2", p.getLastOrder ().size () == 2);
    }

    // ---------- non-functional checks ----------

    private static void n1SortingPerformance () {
        section ("N1  Non-functional: sorting 10,000 requests (time and number of comparisons)");
        int n = 10000;
        Random rnd = new Random (7);
        List <Integer> arrivals = new ArrayList <> ();
        for (int a = 1; a <= n; a++) { arrivals.add (a); }
        java.util.Collections.shuffle (arrivals, rnd);
        List <Request> list = new ArrayList <> ();
        for (int k = 0; k < n; k++) {
            list.add (new Request ("Q" + k, "R001", 1, arrivals.get (k), 1 + rnd.nextInt (3)));
        }
        Request_Sorter sorter = new Request_Sorter ();
        long start = System.nanoTime ();
        List <Request> sorted = sorter.sortByPriorityThenArrival (list);
        long ms = (System.nanoTime () - start) / 1_000_000;
        int bound = n * (int) Math.ceil (Math.log (n) / Math.log (2));
        System.out.println ("        measured: " + ms + " ms, " + sorter.getComparisons () + " comparisons (bound n*ceil(log2 n) = " + bound + ")");
        boolean ordered = true;
        for (int k = 1; k < n; k++) {
            Request a = sorted.get (k - 1);
            Request b = sorted.get (k);
            if (a.getPriority () > b.getPriority ()
                    || (a.getPriority () == b.getPriority () && a.getArrivalNumber () > b.getArrivalNumber ())) {
                ordered = false;
            }
        }
        check ("result is correctly ordered", ordered && sorted.size () == n);
        check ("comparisons <= n * ceil(log2 n)  (merge sort is O(n log n))", sorter.getComparisons () <= bound);
        check ("finishes in under 1000 ms", ms < 1000);
    }

    private static void n2PersistencePerformance () throws IOException {
        section ("N2  Non-functional: process, save and load a full system (1,000 items, 1,000 requests)");
        Pantry_Storage s = new Pantry_Storage ();
        for (int k = 0; k < 1000; k++) {
            s.registerItem (String.format ("A%03d", k), "Item " + k, 5);
        }
        for (int k = 0; k < 1000; k++) {                       // Q000-Q999 is the largest valid request-ID space
            s.registerRequest (String.format ("Q%03d", k), String.format ("A%03d", k % 1000), 1 + k % 7, 1 + k % 3);
        }
        Request_Processor p = new Request_Processor (s);
        long t0 = System.nanoTime ();
        p.processAll (Processing_Mode.PRIORITY);
        long processMs = (System.nanoTime () - t0) / 1_000_000;
        check ("every one of the 1,000 requests got exactly one stock check", p.getLastStockChecks () == 1000);
        check ("no stock went negative", s.getItems ().stream ().allMatch (i -> i.getStock () >= 0));

        Path file = Files.createTempFile ("pantry_big", ".tsv");
        try {
            String expected = describe (s);
            long t1 = System.nanoTime ();
            Pantry_Persistence.save (s, file);
            long saveMs = (System.nanoTime () - t1) / 1_000_000;
            long t2 = System.nanoTime ();
            Pantry_Persistence.Snapshot snap = Pantry_Persistence.load (file);
            Pantry_Storage back = new Pantry_Storage ();
            back.restore (snap.items (), snap.requests ());
            long loadMs = (System.nanoTime () - t2) / 1_000_000;
            System.out.println ("        measured: process " + processMs + " ms, save " + saveMs + " ms, load " + loadMs
                    + " ms, file " + Files.size (file) + " bytes");
            check ("loaded state is identical to the saved state", describe (back).equals (expected));
            check ("process + save + load together finish in under 2000 ms", processMs + saveMs + loadMs < 2000);
        } finally {
            Files.deleteIfExists (file);
        }
    }
}