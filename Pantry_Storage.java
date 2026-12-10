package Community_Pantry_Management_System;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * Storage component (in memory; Pantry_Persistence saves and loads snapshots)
 *
 *  - ArrayList  items            : keeps items in registration order for display
 *  - HashMap    itemIndex        : item lookup by ID
 *  - ArrayList  history          : every request ever registered, never removed (arrival order)
 *  - HashMap    requestIndex     : duplicate-ID check / lookup by request ID
 *  - Queue      pending          : PENDING requests in arrival order (LinkedList)
 *
 * The history, the index and the queue all hold the SAME Request objects, so a status change is visible everywhere
 *
 * Values arriving here are already validated by Validator
 * This class enforces the rules that depend on stored data: uniqueness and "item must exist"
 * A rejected registration changes nothing
 *
 * Version 2 changes (see CHANGELOG.md):
 *  - NEW  hasItem / hasRequest (read-only checks, from the Version 1 defect-2 and improvement fixes)
 *  - NEW  registerRequest with a priority (the 3-argument version still gives NORMAL)
 *  - NEW  takePendingBatch: hands the whole pending batch to the processor and empties the queue
 *  - NEW  restore: replaces the whole state from a loaded snapshot, all or nothing
 */

public class Pantry_Storage {
    private final List <Item> items = new ArrayList <> ();
    private final Map <String, Item> itemIndex = new HashMap <> ();
    private final List <Request> history = new ArrayList <> ();
    private final Map <String, Request> requestIndex = new HashMap <> ();
    private final Queue <Request> pending = new LinkedList <> ();
    private int lastArrivalNumber = 0;

    // ---------- items ----------

    public Item registerItem (String id, String name, int stock) {
        if (itemIndex.containsKey (id)) {
            throw new IllegalArgumentException ("Item ID " + id + " already exists.");
        }
        Item item = new Item (id, name, stock);
        items.add (item);
        itemIndex.put (id, item);
        return item;
    }

    // Returns the item, or null if the ID is unknown
    public Item findItem (String id) {
        return itemIndex.get (id);
    }

    public boolean hasItem (String id) {
        return itemIndex.containsKey (id);
    }

    public List <Item> getItems () {
        return Collections.unmodifiableList (items);
    }

    // ---------- requests ----------

    // Version 1 signature: default priority NORMAL
    public Request registerRequest (String id, String itemId, int quantity) {
        return registerRequest (id, itemId, quantity, Priority.NORMAL);
    }

    public Request registerRequest (String id, String itemId, int quantity, int priority) {
        if (requestIndex.containsKey (id)) {
            throw new IllegalArgumentException (
                    "Request ID " + id + " has already been used in this session.");
        }
        if (!itemIndex.containsKey (itemId)) {
            throw new IllegalArgumentException ("Item ID " + itemId + " does not exist.");
        }
        if (!Priority.isValid (priority)) {
            throw new IllegalArgumentException ("Priority must be 1 (HIGH), 2 (NORMAL) or 3 (LOW).");
        }
        lastArrivalNumber++;                         // only after every check has passed
        Request request = new Request (id, itemId, quantity, lastArrivalNumber, priority);
        history.add (request);
        requestIndex.put (id, request);
        pending.add (request);                        // rear of the queue
        return request;
    }

    public boolean hasRequest (String id) {
        return requestIndex.containsKey (id);
    }

    public boolean hasPending () {
        return !pending.isEmpty ();
    }

    // Removes and returns the oldest pending request (front of the queue), or null
    public Request pollNextPending () {
        return pending.poll ();
    }

    public int pendingCount () {
        return pending.size ();
    }

    /**
     * Empties the queue and returns every request that is still PENDING, in arrival order.
     * The requests stay in the history; only the processing queue is emptied.
     */
    public List <Request> takePendingBatch () {
        List <Request> batch = new ArrayList <> ();
        while (!pending.isEmpty ()) {
            Request r = pending.poll ();
            if (r.getStatus () == Status.PENDING) {   // only PENDING requests are ever processed
                batch.add (r);
            }
        }
        return batch;
    }

    public List <Request> getHistory () {
        return Collections.unmodifiableList (history);
    }

    public int getLastArrivalNumber () {
        return lastArrivalNumber;
    }

    // ---------- loading a snapshot ----------

    /**
     * Replaces the entire state with the given items and requests.
     * Everything is checked BEFORE anything is changed, so a refused restore leaves the
     * current state exactly as it was. Stock is taken from the items as given: it is never
     * deducted again for FULFILLED requests.
     * Afterwards request IDs stay unique and the next arrival number is the largest stored one plus 1.
     */
    public void restore (List <Item> newItems, List <Request> newRequests) {
        Map <String, Item> newItemIndex = new HashMap <> ();
        for (Item item : newItems) {
            if (newItemIndex.put (item.getId (), item) != null) {
                throw new IllegalArgumentException ("Duplicate item ID " + item.getId () + ".");
            }
        }
        Map <String, Request> newRequestIndex = new HashMap <> ();
        int maxArrival = 0;
        for (Request r : newRequests) {
            if (newRequestIndex.put (r.getId (), r) != null) {
                throw new IllegalArgumentException ("Duplicate request ID " + r.getId () + ".");
            }
            if (!newItemIndex.containsKey (r.getItemId ())) {
                throw new IllegalArgumentException (
                        "Request " + r.getId () + " refers to unknown item " + r.getItemId () + ".");
            }
            maxArrival = Math.max (maxArrival, r.getArrivalNumber ());
        }

        List <Request> byArrival = new Request_Sorter ().sortByArrival (newRequests);
        for (int k = 1; k < byArrival.size (); k++) {
            if (byArrival.get (k).getArrivalNumber () == byArrival.get (k - 1).getArrivalNumber ()) {
                throw new IllegalArgumentException (
                        "Duplicate arrival number " + byArrival.get (k).getArrivalNumber () + ".");
            }
        }

        // every check passed: now replace the state
        items.clear ();
        items.addAll (newItems);
        itemIndex.clear ();
        itemIndex.putAll (newItemIndex);
        history.clear ();
        history.addAll (byArrival);
        requestIndex.clear ();
        requestIndex.putAll (newRequestIndex);
        pending.clear ();
        for (Request r : byArrival) {
            if (r.getStatus () == Status.PENDING) {
                pending.add (r);
            }
        }
        lastArrivalNumber = maxArrival;
    }
}