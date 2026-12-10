package Community_Pantry_Management_System;

import java.util.ArrayList;
import java.util.List;

/**
 * Processing component: orders one batch of pending requests and applies the stock decision.
 * Rule: fulfill only if the WHOLE quantity is available, otherwise REJECT and leave stock unchanged.
 * The stock decision is identical in both modes; only the ORDER differs.
 *
 *   FIFO     : increasing arrival number (the order in which the queue holds them)
 *   PRIORITY : increasing priority, then arrival number (Request_Sorter, recursive merge sort)
 *
 * The mode applies to the whole batch. Processed requests leave the queue but stay in the history
 * with their new status, so processing again finds nothing to do and cannot issue stock twice.
 * A REJECTED request is never retried automatically.
 *
 * Version 2 changes: processAll(mode) is new; processAllPending() is kept and means FIFO.
 */

public class Request_Processor {
    private final Pantry_Storage storage;
    private final Request_Sorter sorter = new Request_Sorter ();

    // figures about the most recent batch, used by the report and the efficiency evaluation
    private Processing_Mode lastMode = Processing_Mode.FIFO;
    private List <Request> lastOrder = new ArrayList <> ();
    private int lastStockChecks = 0;
    private long lastSortComparisons = 0;

    public Request_Processor (Pantry_Storage storage) {
        this.storage = storage;
    }

    // Version 1 behaviour, unchanged
    public List <Process_Result> processAllPending () {
        return processAll (Processing_Mode.FIFO);
    }

    public List <Process_Result> processAll (Processing_Mode mode) {
        if (mode == null) {
            throw new IllegalArgumentException ("A processing mode must be chosen.");
        }
        List <Request> batch = storage.takePendingBatch ();   // PENDING only, arrival order
        List <Request> ordered;
        lastSortComparisons = 0;
        if (mode == Processing_Mode.PRIORITY) {
            ordered = sorter.sortByPriorityThenArrival (batch);
            lastSortComparisons = sorter.getComparisons ();
        } else {
            ordered = batch;                                   // queue order is already arrival order
        }

        lastMode = mode;
        lastOrder = new ArrayList <> (ordered);
        lastStockChecks = 0;

        List <Process_Result> results = new ArrayList <> ();
        for (Request request : ordered) {
            if (request.getStatus () != Status.PENDING) {
                continue;                            // safety check: only PENDING is processed
            }
            results.add (processOne (request));
        }
        return results;
    }

    private Process_Result processOne (Request request) {
        Item item = storage.findItem (request.getItemId ());
        if (item == null) {                          // defensive: cannot happen while deletion is out of scope
            request.setStatus (Status.REJECTED);
            return new Process_Result (request, 0, 0, "Item not found");
        }
        int before = item.getStock ();
        lastStockChecks++;                           // one stock check per request decided
        if (item.hasEnough (request.getQuantity ())) {
            item.reduceStock (request.getQuantity ());
            request.setStatus (Status.FULFILLED);
            return new Process_Result (request, before, item.getStock (), "Request fulfilled");
        }
        request.setStatus (Status.REJECTED);          // stock untouched
        return new Process_Result (request, before, before, "Insufficient stock");
    }

    public Processing_Mode getLastMode ()   { return lastMode; }
    public List <Request> getLastOrder ()   { return new ArrayList <> (lastOrder); }
    public int getLastStockChecks ()        { return lastStockChecks; }
    public long getLastSortComparisons ()   { return lastSortComparisons; }
}