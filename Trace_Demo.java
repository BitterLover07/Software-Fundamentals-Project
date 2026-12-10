package Community_Pantry_Management_System;

import java.util.ArrayList;
import java.util.List;

/**
 * Evidence generator for the report (Parts B and E). Run its main method to print:
 *  1. the recursive merge sort split/merge trace for the required project dataset
 *  2. FIFO and PRIORITY results on independent fresh runs, with stock checks and sort comparisons
 */
public class Trace_Demo {
    public static void main (String [] args) {
        List <Request> dataset = new ArrayList <> ();
        dataset.add (new Request ("Q001", "R001", 3, 1, Priority.NORMAL));
        dataset.add (new Request ("Q002", "O001", 5, 2, Priority.HIGH));
        dataset.add (new Request ("Q003", "R001", 8, 3, Priority.HIGH));
        dataset.add (new Request ("Q004", "R001", 2, 4, Priority.LOW));

        System.out.println ("=== Merge sort trace: order by priority, then arrival number ===");
        Request_Sorter sorter = new Request_Sorter ();
        sorter.setTraceEnabled (true);
        List <Request> sorted = sorter.sortByPriorityThenArrival (dataset);
        for (String line : sorter.getTrace ()) {
            System.out.println (line);
        }
        System.out.println ("Result: " + Request_Sorter.describe (sorted));
        System.out.println ("Recursive calls: " + sorter.getRecursiveCalls () + ", key comparisons: " + sorter.getComparisons ());

        for (Processing_Mode mode : Processing_Mode.values ()) {
            Pantry_Storage s = new Pantry_Storage ();            // a NEW initial state for each mode
            s.registerItem ("R001", "Rice packs", 10);
            s.registerItem ("O001", "Oil bottles", 4);
            for (Request r : dataset) {
                s.registerRequest (r.getId (), r.getItemId (), r.getQuantity (), r.getPriority ());
            }
            Request_Processor p = new Request_Processor (s);
            Report_Service rep = new Report_Service (s);
            List <Process_Result> results = p.processAll (mode);

            System.out.println ();
            System.out.println ("=== " + mode + " (fresh run) ===");
            System.out.println (rep.formatOrder (p.getLastOrder ()));
            for (Process_Result r : results) {
                System.out.println (rep.formatResult (r));
            }
            System.out.println ("Final stock: R001 = " + s.findItem ("R001").getStock () + ", O001 = " + s.findItem ("O001").getStock ());
            System.out.println (rep.summary ());
            System.out.println ("Stock checks: " + p.getLastStockChecks () + ", sorting comparisons: " + p.getLastSortComparisons ());
        }
    }
}