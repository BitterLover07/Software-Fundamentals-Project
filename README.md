# Software-Fundamentals-Project
Community Pantry Management System (Version 2)

Module: BIT1244 Software Fundamentals
Project: Individual Project
Student: Thow Khay Wei
Student ID: SCSJ2500275
Programming Language: Java (Console Application)

1. Project Overview

This project extends the Version 1 Community Pantry Management System.

The original application supported item registration, item lookup, request registration, first-in-first-out (FIFO) processing, request history, and low-stock reporting.

Version 2 introduces additional functionality, including:

Priority-based request processing
Recursive Merge Sort
Selectable FIFO and PRIORITY processing modes
TSV snapshot saving and loading
Request status and arrival-number restoration
Summary reporting
Extended automated testing

The main objective is to provide a reliable pantry management system that processes requests accurately, prevents invalid stock deductions, and maintains complete request history.

2. Main Features
Item Management
Register pantry items with unique IDs.
Search for registered items.
Display current stock quantities.
Generate low-stock reports.
Request Management
Register requests with unique IDs.
Assign automatic arrival numbers.
Assign request priorities:
1 = HIGH
2 = NORMAL
3 = LOW
Maintain request statuses:
PENDING
FULFILLED
REJECTED
Request Processing
FIFO processing based on arrival order.
PRIORITY processing based on priority and arrival number.
Recursive Merge Sort for priority ordering.
Prevent partial fulfilment.
Prevent negative stock.
Prevent repeated stock deductions.
Data Persistence
Save the current system state into a UTF-8 TSV file.
Restore items, stock quantities, and request history.
Restore arrival numbers, priorities, and statuses.
Reject malformed snapshot files.
Preserve existing data when loading fails.
Testing
Regression testing
Functional testing
Algorithm testing
Boundary and invalid-input testing
Integration testing
System testing
Non-functional testing
3. Project Structure
Software-Fundamentals-Project/
│
├── README.md
│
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


Note: This structure assumes that the Java files are stored inside src/Community_Pantry_Management_System/.

4. How to Run the Project
Requirements
Java Development Kit (JDK)
Eclipse IDE for Java Developers or another compatible Java IDE
Steps

Download or clone this repository.

Open Eclipse IDE.

Import the existing Java project into Eclipse.

Ensure all Java files are inside the package:

Community_Pantry_Management_System

Open Pantry_App.java.

Right-click the file.

Select Run As → Java Application.

Follow the instructions displayed in the console.

If the repository contains only the src folder rather than a complete Eclipse project, create a new Java project in Eclipse and import the source package.

Main Runnable Classes
Class	Purpose
Pantry_App.java	Runs the main interactive application
Pantry_Tests.java	Executes automated tests
Trace_Demo.java	Demonstrates recursive Merge Sort and processing modes

The remaining classes are supporting components used by these three runnable classes.

5. Main Menu Functions
Option	Function
1	Register item
2	Find item
3	Register request
4	Process pending requests
5	Display request history
6	Low-stock report
7	Display all items
8	Load Version 1 sample data
9	Load Version 2 project comparison data
10	Save TSV snapshot
11	Load TSV snapshot
12	Display request-status summary
0	Exit
Option 8: Version 1 Sample Data

Loads the original Version 1 sample dataset.

All requests are automatically assigned NORMAL priority because the original Version 1 system did not support priority levels.

This function supports regression testing to confirm that Version 1 behaviour remains correct.

Option 9: Version 2 Project Comparison Data

Loads the required project dataset containing two pantry items and four requests with different priorities.

This dataset is used to compare FIFO and PRIORITY processing.

Note: Options 8 and 9 only load data. Requests must be processed separately using Option 4.

6. Processing Modes
FIFO Mode

FIFO stands for First-In, First-Out.

Requests are processed according to their arrival numbers, starting with the earliest request.

PRIORITY Mode

Requests are processed according to:

Priority level, ascending.
Arrival number, ascending when priorities are equal.

The system uses a custom recursive Merge Sort implemented in Request_Sorter.java.

The algorithm includes:

Base case
Splitting
Recursive calls
Merging
Algorithm Complexity
Measurement	Complexity
Time complexity	O(n log n)
Additional space complexity	O(n)
Recursion depth	O(log n)

Here, n represents the total number of requests being sorted.

7. Project Comparison Dataset
Initial Items
Item ID	Item Name	Initial Stock
R001	Rice packs	10
O001	Oil bottles	4
Requests
Arrival	Request ID	Item ID	Quantity	Priority
1	Q001	R001	3	NORMAL (2)
2	Q002	O001	5	HIGH (1)
3	Q003	R001	8	HIGH (1)
4	Q004	R001	2	LOW (3)
FIFO Processing

To demonstrate FIFO:

Start a fresh application.
Select Option 9.
Select Option 4.
Choose Mode 1 (FIFO).

Expected processing order:

Q001 → Q002 → Q003 → Q004


Expected final stock:

R001 = 5
O001 = 4

PRIORITY Processing

To demonstrate PRIORITY:

Restart the application.
Select Option 9.
Select Option 4.
Choose Mode 2 (PRIORITY).

Expected processing order:

Q002 → Q003 → Q001 → Q004


Expected final stock:

R001 = 0
O001 = 4

Comparison Summary
Measurement	FIFO	PRIORITY
Fulfilled requests	2	2
Rejected requests	2	2
Pending requests	0	0
Stock checks	4	4
Final R001 stock	5	0
Final O001 stock	4	4

Both processing modes produce two fulfilled and two rejected requests, but different requests are fulfilled because the processing order changes.

8. Save and Load Demonstration

The system supports saving and loading the complete pantry state using TSV (Tab-Separated Values) files.

Saving a Snapshot

Run Pantry_App.java.

Select Option 9 to load the project dataset.

Select Option 4.

Choose Mode 2 (PRIORITY).

After processing, select Option 10.

Enter the filename:

priority_processed_snapshot.tsv

The program saves the current state.

Loading a Snapshot

Restart Pantry_App.java.

Select Option 11.

Enter:

priority_processed_snapshot.tsv

The system validates and restores the saved data.

The restored state should contain:

Items: 2
Requests: 4
Next arrival number: 5

R001 stock: 0
O001 stock: 4

FULFILLED: 2
REJECTED: 2
PENDING: 0

Preventing Duplicate Stock Deduction

After loading the processed snapshot, select Option 4 again.

The program should display:

There are no pending requests to process.


This demonstrates that completed requests are not processed again and stock is not deducted twice.

Invalid Snapshot Protection

The system validates snapshot records before replacing the current state.

If a snapshot contains invalid data, loading is rejected and the existing system state remains unchanged.

9. Automated Testing

The project includes an automated testing class named Pantry_Tests.java.

To run the tests:

Open Pantry_Tests.java in Eclipse.
Right-click the file.
Select Run As → Java Application.
Wait for the test suite to complete.
Test Coverage

The automated tests cover:

Version 1 regression
FIFO and PRIORITY processing
Recursive Merge Sort
Priority tie handling
Empty and single-element sorting
Invalid input validation
Duplicate and unknown identifiers
Repeated processing
Save/load round trips
Malformed snapshot rejection
End-to-end menu operation
Stock boundary conditions
Reporting functions
Non-functional performance
Automated Test Result

The recorded execution produced:

=== RESULT: 137 passed, 0 failed ===

10. Non-Functional Testing

Two measurable non-functional tests were conducted.

N1: Recursive Merge Sort Performance

Workload: 10,000 requests

Measurement	Result
Execution time	102 ms
Comparisons	120,483
Comparison bound	140,000
Acceptance limit	Under 1,000 ms
Result	PASS

The results demonstrate that the sorting algorithm completed within the required time and comparison limits.

N2: Processing and Persistence Performance

Workload: 1,000 items and 1,000 requests

Measurement	Result
Processing time	7 ms
Saving time	6 ms
Loading time	20 ms
Combined time	33 ms
Snapshot size	58,533 bytes
Acceptance limit	Under 2,000 ms
Result	PASS

Additional checks confirmed:

Exactly one stock check per processed request.
No negative stock.
Loaded state identical to saved state.

Note: Performance measurements represent one recorded execution. Actual execution times may vary depending on hardware, operating system, and Java runtime.

11. Version History
Version 1

The original Community Pantry Management System supported:

Item registration and lookup
Request registration
FIFO processing
Request history
Low-stock reporting
In-memory storage
Version 2

The extended system introduces:

Priority-based request processing
Selectable FIFO and PRIORITY modes
Recursive Merge Sort
TSV snapshot persistence
Status and arrival-number restoration
Summary reporting
Extended automated testing
Version 1 Repository

https://github.com/BitterLover07/Software-Fundamentals-Assignment.git

12. Author

Name: Thow Khay Wei
Student ID: SCSJ2500275
Module: BIT1244 Software Fundamentals
Project: Community Pantry Management System Version 2
