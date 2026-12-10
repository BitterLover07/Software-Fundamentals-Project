package Community_Pantry_Management_System;

/**
 * A request for a quantity of one item. The arrival number is assigned by the program.
 *
 * CHANGED in Version 2: added a priority (1 HIGH, 2 NORMAL, 3 LOW) and a constructor that can
 * restore a saved status. The original 4-argument constructor is kept: it gives priority NORMAL
 * and status PENDING, so every Version 1 caller still compiles and behaves the same.
 */
public class Request {
    private final String id;
    private final String itemId;
    private final int quantity;
    private final int arrivalNumber;
    private final int priority;
    private Status status;

    // Version 1 constructor (kept): default priority NORMAL, status PENDING
    public Request (String id, String itemId, int quantity, int arrivalNumber) {
        this (id, itemId, quantity, arrivalNumber, Priority.NORMAL, Status.PENDING);
    }

    // New request with a chosen priority, status PENDING
    public Request (String id, String itemId, int quantity, int arrivalNumber, int priority) {
        this (id, itemId, quantity, arrivalNumber, priority, Status.PENDING);
    }

    // Full constructor, used when a saved snapshot is loaded
    public Request (String id, String itemId, int quantity, int arrivalNumber, int priority, Status status) {
        if (!Priority.isValid (priority)) {
            throw new IllegalArgumentException ("Priority must be 1, 2 or 3.");
        }
        if (status == null) {
            throw new IllegalArgumentException ("Status must not be null.");
        }
        this.id = id;
        this.itemId = itemId;
        this.quantity = quantity;
        this.arrivalNumber = arrivalNumber;
        this.priority = priority;
        this.status = status;
    }

    public String getId ()          {return id;}
    public String getItemId ()      {return itemId;}
    public int getQuantity ()       {return quantity;}
    public int getArrivalNumber ()  {return arrivalNumber;}
    public int getPriority ()       {return priority;}
    public Status getStatus ()      {return status;}

    public void setStatus (Status status) {
        this.status = status;
    }
}