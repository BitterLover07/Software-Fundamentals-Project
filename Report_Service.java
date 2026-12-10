package Community_Pantry_Management_System;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reporting component: builds text for the user; never changes stored data
 * Version 2 changes: request lines show the priority; new summary and stock before/after reports.
 */

public class Report_Service {
    private final Pantry_Storage storage;

    public Report_Service (Pantry_Storage storage) {
        this.storage = storage;
    }

    public String formatItem (Item item) {
        return String.format ("%-6s %-25s Stock: %d", item.getId (), item.getName (), item.getStock ());
    }

    public String formatRequest (Request r) {
        return String.format ("#%-3d %-6s Item: %-6s Qty: %-5d Priority: %d %-6s %s",
                r.getArrivalNumber (), r.getId (), r.getItemId (), r.getQuantity (),
                r.getPriority (), Priority.label (r.getPriority ()), r.getStatus ());
    }

    public String formatResult (Process_Result p) {
        Request r = p.request ();
        return String.format ("%s (%s x%d, priority %d) -> %s | %s | stock %d -> %d",
                r.getId (), r.getItemId (), r.getQuantity (), r.getPriority (), r.getStatus (),
                p.message (), p.stockBefore (), p.stockAfter ());
    }

    // Items whose stock is LESS THAN OR EQUAL TO the threshold
    public List <Item> lowStockItems (int threshold) {
        List <Item> low = new ArrayList <> ();
        for (Item item : storage.getItems ()) {
            if (item.getStock () <= threshold) {
                low.add (item);
            }
        }
        return low;
    }

    // e.g. "Processing order: Q002 -> Q003 -> Q001 -> Q004"
    public String formatOrder (List <Request> order) {
        StringBuilder sb = new StringBuilder ("Processing order: ");
        for (int k = 0; k < order.size (); k++) {
            if (k > 0) {
                sb.append (" -> ");
            }
            sb.append (order.get (k).getId ());
        }
        return sb.toString ();
    }

    // One line per item: stock before and after a batch. 'before' maps item ID -> stock.
    public List <String> formatStockChange (Map <String, Integer> before) {
        List <String> lines = new ArrayList <> ();
        for (Item item : storage.getItems ()) {
            Integer old = before.get (item.getId ());
            int oldStock = old == null ? item.getStock () : old;
            lines.add (String.format ("%-6s %-25s stock %d -> %d",
                    item.getId (), item.getName (), oldStock, item.getStock ()));
        }
        return lines;
    }

    public int count (Status status) {
        int n = 0;
        for (Request r : storage.getHistory ()) {
            if (r.getStatus () == status) {
                n++;
            }
        }
        return n;
    }

    // Summary of fulfilled / rejected / pending requests
    public String summary () {
        return String.format ("Summary: FULFILLED %d, REJECTED %d, PENDING %d (total %d requests)",
                count (Status.FULFILLED), count (Status.REJECTED), count (Status.PENDING),
                storage.getHistory ().size ());
    }
}