# Community Pantry Management System (Version 2)

**Module:** BIT1244 Software Fundamentals  
**Project:** Individual Project  
**Student:** Thow Khay Wei  
**Student ID:** SCSJ2500275  
**Language:** Java (console application)

## 1. Project Overview

This project extends the Version 1 Community Pantry Management System. The original application supported item registration, item lookup, request registration, first-in-first-out (FIFO) processing, request history and low-stock reporting. Version 2 adds priority-based processing, a hand-written recursive Merge Sort, TSV snapshot persistence, summary reporting and extended automated testing.

## 2. Main Features

- Register pantry items with unique IDs, names and stock quantities.
- Find registered items and display current stock.
- Register requests with item ID, quantity and priority.
- Assign each request an automatic arrival number.
- Process pending requests using **FIFO** or **PRIORITY** mode.
- Use three priority levels: **1 = HIGH**, **2 = NORMAL**, **3 = LOW**.
- Sort PRIORITY batches by priority ascending, then arrival number ascending.
- Fulfil a request only when the entire requested quantity is available; otherwise reject it without deducting stock.
- Retain request history with **PENDING**, **FULFILLED** and **REJECTED** statuses.
- Display low-stock reports, item listings and request-status summaries.
- Save and load UTF-8 tab-separated-value (`.tsv`) snapshots.
- Reject malformed snapshots without replacing the current valid state.
- Restore request history, pending queue and the next arrival number.

## 3. Project Structure

```text
Software-Fundamentals-Project/
├── README.md
└── src/
    └── Community_Pantry_Management_System/
        ├── Item.java
        ├── Pantry_App.java
        ├── Pantry_Persistence.java
        ├── Pantry_Storage.java
        ├── Pantry_Tests.java
        ├── Priority.java
        ├── Process_Result.java
        ├── Processing_Mode.java
        ├── Report_Service.java
        ├── Request.java
        ├── Request_Processor.java
        ├── Request_Sorter.java
        ├── Status.java
        ├── Trace_Demo.java
        └── Validator.java
```

**Note:** This tree assumes the Java files are uploaded under `src/Community_Pantry_Management_System/`, matching their declared Java package. If your GitHub folders differ, update this section to match the uploaded structure.

## 4. How to Run in Eclipse

1. Install a JDK compatible with the source code and open **Eclipse IDE for Java Developers**.
2. Import the project using **File > Import > General > Existing Projects into Workspace** if you uploaded the complete Eclipse project. If the repository contains only the `src` folder, create a Java project and copy/import the package into its `src` directory.
3. Ensure all 15 Java source files are in the package `Community_Pantry_Management_System`.
4. Right-click **`Pantry_App.java`** and select **Run As > Java Application**.
5. Follow the numbered console menu.

### Other Runnable Classes

| Class | Purpose |
|---|---|
| `Pantry_App.java` | Main interactive pantry application |
| `Pantry_Tests.java` | Automated regression, functional, integration, system and non-functional tests |
| `Trace_Demo.java` | Recursive Merge Sort trace and FIFO-versus-PRIORITY demonstration |

Supporting classes are called by these runnable classes and do not need to be launched separately.

## 5. Main Menu

| Option | Function |
|---|---|
| 1 | Register item |
| 2 | Find item |
| 3 | Register request |
| 4 | Process pending requests (select FIFO or PRIORITY) |
| 5 | Display request history |
| 6 | Low-stock report |
| 7 | Display all items |
| 8 | Load Version 1 sample data |
| 9 | Load Version 2 project comparison data |
| 10 | Save TSV snapshot |
| 11 | Load TSV snapshot |
| 12 | Display request-status summary |
| 0 | Exit |

**Option 8:** Loads the original Version 1 sample dataset. Requests receive default **NORMAL** priority in Version 2, supporting regression testing.  
**Option 9:** Loads a different, four-request dataset with mixed priorities to compare FIFO and PRIORITY outcomes. These options load records only; use **Option 4** afterward to process requests.

## 6. Processing Modes

### FIFO

Processes pending requests in ascending arrival-number order.

### PRIORITY

Uses the custom recursive Merge Sort in `Request_Sorter.java` to order pending requests by:

1. Priority ascending (**HIGH = 1**, **NORMAL = 2**, **LOW = 3**).
2. Arrival number ascending when priorities are equal.

The sorter implements the base case, splitting, recursive calls and merging. Its time complexity is **O(n log n)**, additional space complexity is **O(n)** and recursion depth is **O(log n)**.

## 7. Required Comparison Dataset

Initial items:

| Item ID | Name | Initial stock |
|---|---|---:|
| R001 | Rice packs | 10 |
| O001 | Oil bottles | 4 |

Requests:

| Arrival | Request ID | Item ID | Quantity | Priority |
|---:|---|---|---:|---|
| 1 | Q001 | R001 | 3 | NORMAL (2) |
| 2 | Q002 | O001 | 5 | HIGH (1) |
| 3 | Q003 | R001 | 8 | HIGH (1) |
| 4 | Q004 | R001 | 2 | LOW (3) |

### Demonstrate FIFO

1. Start a **fresh** `Pantry_App` run.
2. Enter **9** to load the comparison dataset.
3. Enter **4** to process requests.
4. Enter **1** for FIFO.

Expected processing order: `Q001 -> Q002 -> Q003 -> Q004`  
Expected final stock: **R001 = 5**, **O001 = 4**.

### Demonstrate PRIORITY

1. **Restart** `Pantry_App` to obtain a fresh state.
2. Enter **9** to load the same comparison dataset.
3. Enter **4** to process requests.
4. Enter **2** for PRIORITY.

Expected processing order: `Q002 -> Q003 -> Q001 -> Q004`  
Expected final stock: **R001 = 0**, **O001 = 4**.

Both runs produce **2 FULFILLED**, **2 REJECTED**, **0 PENDING** and **4 stock checks**, but they fulfil different requests.

## 8. Save and Load Demonstration

1. Complete the **PRIORITY** demonstration above.
2. Select **Option 10** and save to `priority_processed_snapshot.tsv`.
3. Stop and restart the application.
4. Select **Option 11** and enter `priority_processed_snapshot.tsv` (use the same path where the file was saved).
5. Use **Option 5** to view restored request statuses, **Option 7** for stock and **Option 12** for the summary.
6. Select **Option 4** again. The system should report that no pending requests remain, and stock should remain unchanged.

The TSV snapshot stores current stock and complete request records directly. Processed requests are **not replayed** after loading. Invalid files are rejected before replacing current data.

## 9. Automated Testing

Run **`Pantry_Tests.java`** as a Java Application in Eclipse.

The test suite covers:

- Version 1 regression behaviour
- FIFO and PRIORITY results
- Recursive Merge Sort, equal-priority ties and edge cases
- Invalid input and duplicate identifiers
- Repeated-processing protection
- Save/load round trips and malformed-file rejection
- End-to-end console-menu execution
- Stock boundaries, reporting and batch-mode behaviour
- Two measurable non-functional tests

**Recorded test result:** **137 passed, 0 failed**.

### Non-Functional Results (Recorded Run)

| Test | Workload | Recorded result | Acceptance criterion |
|---|---|---|---|
| N1 | Sort 10,000 requests | 102 ms; 120,483 comparisons | Under 1,000 ms; comparisons <= 140,000 |
| N2 | Process, save and load 1,000 items and 1,000 requests | Process 7 ms; save 6 ms; load 20 ms; combined 33 ms; 58,533-byte snapshot | Combined under 2,000 ms; exactly one stock check per request; no negative stock; restored state identical |

These are measurements from one completed test run. Execution times may vary by computer and Java runtime.

## 10. Version History

- **Version 1:** Item and request management, FIFO processing, request history, low-stock reporting and in-memory storage.
- **Version 2:** Priorities, selectable processing modes, recursive Merge Sort, TSV persistence, restoration safeguards, status summaries and extended automated testing.

**Version 1 baseline repository:** [Software Fundamentals Assignment](https://github.com/BitterLover07/Software-Fundamentals-Assignment.git)

## 11. Author

**Thow Khay Wei**  
**Student ID:** SCSJ2500275  
**Module:** BIT1244 Software Fundamentals
