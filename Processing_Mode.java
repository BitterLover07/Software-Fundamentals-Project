package Community_Pantry_Management_System;

/** NEW in Version 2: how one batch of pending requests is ordered before processing. */
public enum Processing_Mode {
    FIFO,        // increasing arrival number
    PRIORITY     // increasing priority, then increasing arrival number (own recursive merge sort)
}