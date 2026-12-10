package Community_Pantry_Management_System;

import java.util.ArrayList;
import java.util.List;

/**
 * NEW in Version 2: ordering component. A hand-written RECURSIVE MERGE SORT (no library sort).
 *
 *   sortByPriorityThenArrival : increasing priority, then increasing arrival number (PRIORITY mode)
 *   sortByArrival             : increasing arrival number (used to rebuild the queue after a load)
 *
 * Algorithm (divide and conquer):
 *   base case  : a list with 0 or 1 request is already sorted
 *   divide     : split the list at the middle into a left half and a right half
 *   conquer    : sort each half by a recursive call
 *   combine    : merge the two sorted halves; when keys are equal the LEFT request goes first,
 *                which makes the sort stable
 * Time O(n log n) in every case, extra space O(n). The input list is never modified.
 *
 * The sorter counts key comparisons and recursive calls, and can record a split/merge trace.
 * These figures are used for the efficiency evaluation (Part E) and the report trace (Part B).
 */
public class Request_Sorter {
    private enum Key { PRIORITY_THEN_ARRIVAL, ARRIVAL }

    private long comparisons;
    private int recursiveCalls;
    private boolean traceEnabled;
    private final List <String> trace = new ArrayList <> ();

    public void setTraceEnabled (boolean enabled) { this.traceEnabled = enabled; }
    public long getComparisons ()                { return comparisons; }
    public int getRecursiveCalls ()              { return recursiveCalls; }
    public List <String> getTrace ()             { return new ArrayList <> (trace); }

    public List <Request> sortByPriorityThenArrival (List <Request> requests) {
        return start (requests, Key.PRIORITY_THEN_ARRIVAL);
    }

    public List <Request> sortByArrival (List <Request> requests) {
        return start (requests, Key.ARRIVAL);
    }

    private List <Request> start (List <Request> requests, Key key) {
        if (requests == null) {
            throw new IllegalArgumentException ("The list to sort must not be null.");
        }
        comparisons = 0;
        recursiveCalls = 0;
        trace.clear ();
        return mergeSort (new ArrayList <> (requests), key, 0);
    }

    // ---------- the recursive algorithm ----------

    private List <Request> mergeSort (List <Request> list, Key key, int depth) {
        recursiveCalls++;
        if (list.size () <= 1) {                                   // BASE CASE
            note (depth, "base case " + describe (list));
            return list;
        }
        int middle = list.size () / 2;                              // DIVIDE
        List <Request> leftPart  = new ArrayList <> (list.subList (0, middle));
        List <Request> rightPart = new ArrayList <> (list.subList (middle, list.size ()));
        note (depth, "split " + describe (list) + " -> " + describe (leftPart) + " | " + describe (rightPart));

        List <Request> left  = mergeSort (leftPart, key, depth + 1);    // CONQUER (recursive calls)
        List <Request> right = mergeSort (rightPart, key, depth + 1);

        List <Request> merged = merge (left, right, key);               // COMBINE
        note (depth, "merge " + describe (left) + " + " + describe (right) + " -> " + describe (merged));
        return merged;
    }

    private List <Request> merge (List <Request> left, List <Request> right, Key key) {
        List <Request> result = new ArrayList <> (left.size () + right.size ());
        int i = 0;
        int j = 0;
        while (i < left.size () && j < right.size ()) {
            if (compare (left.get (i), right.get (j), key) <= 0) {   // <= keeps equal keys in order (stable)
                result.add (left.get (i++));
            } else {
                result.add (right.get (j++));
            }
        }
        while (i < left.size ())  { result.add (left.get (i++)); }
        while (j < right.size ()) { result.add (right.get (j++)); }
        return result;
    }

    // Negative: a goes first. Positive: b goes first. Counts one key comparison.
    private int compare (Request a, Request b, Key key) {
        comparisons++;
        if (key == Key.PRIORITY_THEN_ARRIVAL && a.getPriority () != b.getPriority ()) {
            return Integer.compare (a.getPriority (), b.getPriority ());
        }
        return Integer.compare (a.getArrivalNumber (), b.getArrivalNumber ());
    }

    // ---------- trace helpers ----------

    private void note (int depth, String text) {
        if (traceEnabled) {
            trace.add ("  ".repeat (depth) + text);
        }
    }

    // e.g. [Q003(P1,#3), Q004(P3,#4)]
    public static String describe (List <Request> list) {
        StringBuilder sb = new StringBuilder ("[");
        for (int k = 0; k < list.size (); k++) {
            Request r = list.get (k);
            if (k > 0) {
                sb.append (", ");
            }
            sb.append (r.getId ()).append ("(P").append (r.getPriority ())
              .append (",#").append (r.getArrivalNumber ()).append (")");
        }
        return sb.append ("]").toString ();
    }
}