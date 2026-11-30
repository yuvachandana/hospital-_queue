# Hospital Emergency Patient Queue Management System

*A Data Structures & Algorithms Project using a Custom Min-Heap, Priority Queue and HashMap*

(Add before submission: student name, roll number, class, guide name, college, academic year.)

---

## 1. Title

**Hospital Emergency Patient Queue Management System** using Heap, Priority Queue and HashMap (Java, Spring Boot).

## 2. Abstract

In a hospital emergency department the order of treatment must depend on medical severity, not on arrival order. A simple first-come-first-served queue can delay a critical patient behind patients with minor complaints. This project implements an emergency patient management system whose core is a set of hand-written data structures: an array-based **min-heap**, a **priority queue** built on that heap, and a **HashMap** that stores patient records by Patient ID. Patients have five emergency levels (Critical = 1 to Normal = 5); the heap always keeps the most urgent patient at the root, ties are resolved by arrival time. Registration, treatment, priority change and removal run in O(log n), peeking at the next patient runs in O(1) and searching by ID takes O(1) on average. The system is a Spring Boot REST application with a plain HTML/CSS/JavaScript dashboard that includes a live visualization of the heap tree, the heap array and the hash table. The project is tested with JUnit tests, including 100,000-element stress tests.

## 3. Introduction

Triage is the process of sorting patients by urgency. Computers can support triage with a priority queue: an abstract data type where every element carries a priority and the highest priority element is served first. The heap is the standard efficient implementation of a priority queue. A hash table gives fast access to a record by its key. This project applies these three structures to a real-world problem and presents them with a web interface so that their behaviour can be seen while the program runs.

## 4. Problem Statement

Design and implement a system that registers emergency patients, always selects the most critical waiting patient for treatment, allows a patient's severity to change while waiting, supports instant lookup of any patient by ID, and keeps statistics and history, using efficient data structures instead of repeated sorting.

## 5. Objectives

1. Implement a min-heap from scratch (insert, peek, extractMin, heapifyUp, heapifyDown).
2. Build a priority queue on the heap with a fair tie-breaking rule (priority, then arrival time).
3. Use a HashMap for O(1) average patient lookup, add, update and delete.
4. Support dynamic priority changes without sorting the full list.
5. Provide a usable web dashboard and a visualization of the internal structures.
6. Analyse time and space complexity and verify correctness with automated tests.

## 6. Existing System

Many small clinics manage emergency patients on paper registers or with a simple FIFO queue/token system (or an ArrayList that is sorted again when something changes). A nurse decides manually who goes next.

## 7. Limitations of the Existing System

- FIFO ignores medical urgency: a critical patient may wait behind a minor case.
- Manual decisions are error-prone and inconsistent under pressure.
- Re-sorting a list after every change costs O(n log n) per operation.
- Finding a patient in a list or register is O(n).
- Changing a patient's priority needs a manual search and re-ordering.
- No live statistics, no history, no audit of waiting times.

## 8. Proposed System

A web based system in which:

- every patient is stored in a **HashMap** (ID -> record) for O(1) average access;
- every waiting patient is also in a **min-heap** ordered by (priority, arrival time, sequence);
- "Treat Next Patient" performs `extractMin()` on the heap;
- priority updates use an index map to re-position only the changed patient (O(log n));
- a dashboard, queue page, search, history and statistics pages present the data;
- a "DSA Visualization" page shows the heap as a tree and as an array, the last operation's steps, and the hash table.

## 9. System Requirements

**Hardware:** any computer with 4 GB RAM and a modern browser.
**Software:** JDK 17 or newer, Maven 3.6.3+, Spring Boot 3.3.5 (downloaded by Maven), any editor (IntelliJ IDEA / VS Code), Chrome/Edge/Firefox.
**Network:** needed once to download Maven dependencies; the application then runs offline on `localhost:8080`.

## 10. Functional Requirements

| ID | Requirement |
|---|---|
| FR1 | Register a patient with validation (ID, name, age, gender, phone, level, symptoms, arrival time, optional doctor). |
| FR2 | Store the patient in the HashMap and insert into the heap. |
| FR3 | Show the waiting queue ordered by priority then arrival time with waiting duration. |
| FR4 | "Treat Next Patient": extract the highest priority patient and set status IN_TREATMENT. |
| FR5 | Search a patient by ID using the HashMap. |
| FR6 | Update a waiting patient's emergency level and re-position it in the heap. |
| FR7 | Edit patient details, remove/delete a patient. |
| FR8 | Discharge a patient (status COMPLETED) and keep history with search/filter. |
| FR9 | Dashboard and statistics (counts by level/status, average waiting time). |
| FR10 | DSA visualization (heap tree, heap array, hash table, lookup demo, complexity table). |
| FR11 | Load demo data (10 patients) and reset the system. |
| FR12 | Meaningful errors: invalid input, duplicate ID, unknown patient, empty queue. |

## 11. Non-functional Requirements

- **Performance:** O(log n) heap operations, O(1) average lookup; 20,000 patients registered and treated in under one second in tests.
- **Usability:** clean responsive interface, toasts, modals, colour *and* text/number priority indicators.
- **Reliability:** server-side validation; service methods are synchronized so the heap and map cannot be corrupted by concurrent requests.
- **Maintainability:** layered architecture (controller, service, DSA, repository, model); DSA classes independent of Spring.
- **Portability:** runs on any OS with JDK 17+; no database required.
- **Testability:** DSA classes and service are unit-testable without a web server.

## 12. System Architecture

```
 Browser (HTML / CSS / JavaScript)
        |  HTTP + JSON  (REST: /api/...)
        v
 PatientController      -> translates HTTP to service calls, maps exceptions to status codes
        v
 PatientService         -> validation, business rules, statistics
     |             |
     v             v
 PatientRepository   PatientPriorityQueue
 (HashMap)           (comparator + MinHeap<Patient>)
```

Layers: **model** (Patient, EmergencyLevel, PatientStatus), **dsa** (MinHeap, PatientPriorityQueue), **repository** (HashMap storage), **service**, **controller**, **dto**, **exception**. The same `Patient` object is referenced by the HashMap and the heap, so there is a single source of truth.

## 13. DSA Used

**Min-Heap.** Complete binary tree in an array; parent(i) = (i-1)/2, left(i) = 2i+1, right(i) = 2i+2; each parent is more urgent than or equal to its children. Root = next patient.

**Priority Queue.** ADT with `enqueue`, `peek`, `dequeue`, plus `reprioritize` and `remove`. Ordering rule: (1) lower priority number first, (2) earlier arrival time first, (3) lower registration sequence first.

**HashMap.** Key = Patient ID, value = Patient. Operations add/find/update/remove/exists.

**Position map.** A HashMap inside the heap (ID -> array index) maintained on every swap. It supplies the index of an arbitrary patient in O(1), so update and removal need no scan.

## 14. Algorithm

**Register.** Validate input -> reject duplicate ID -> create Patient -> `map.put(id, patient)` -> `heap.insert(patient)`.

**Treat next.** If heap empty -> error. `p = heap.extractMin()`; set status IN_TREATMENT and treatment start time.

**Change priority.** `p = map.get(id)`; check status is WAITING; set new level; `heap.update(id)` (moves up or down).

**Remove waiting patient.** `heap.removeByKey(id)`; `map.remove(id)`.

**Discharge.** Check status IN_TREATMENT; set COMPLETED and discharge time.

## 15. Pseudocode

```
insert(item):
    heap[size] = item;  position[key(item)] = size;  size = size + 1
    heapifyUp(size - 1)

heapifyUp(i):
    while i > 0:
        parent = (i - 1) / 2
        if heap[i] < heap[parent]:          // more urgent
            swap(i, parent);  i = parent
        else: break
    return i

extractMin():
    if size == 0: error "heap is empty"
    root = heap[0]
    removeAt(0)
    return root

removeAt(i):
    delete position[key(heap[i])]
    last = size - 1
    if i == last: heap[last] = null; size = size - 1; return
    heap[i] = heap[last];  position[key(heap[i])] = i
    heap[last] = null;  size = size - 1
    if heapifyUp(i) == i: heapifyDown(i)

heapifyDown(i):
    loop:
        l = 2i + 1;  r = 2i + 2;  smallest = i
        if l < size and heap[l] < heap[smallest]: smallest = l
        if r < size and heap[r] < heap[smallest]: smallest = r
        if smallest == i: break
        swap(i, smallest);  i = smallest
    return i

update(key):                       // priority already changed
    i = position[key]
    if heapifyUp(i) == i: heapifyDown(i)

swap(i, j):
    exchange heap[i], heap[j]
    position[key(heap[i])] = i;  position[key(heap[j])] = j

compare(a, b):
    priority(a) vs priority(b);  then arrivalTime(a) vs arrivalTime(b);  then sequence(a) vs sequence(b)
```

## 16. Flowchart Description

*Registration flow:* Start -> enter patient data -> validate? (No: show field errors, end) -> ID already exists? (Yes: show duplicate error, end) -> create Patient -> store in HashMap -> insert into heap (heapifyUp) -> update dashboard -> show success message -> End.

*Treat-next flow:* Start -> click "Treat Next Patient" -> heap empty? (Yes: show "queue is empty", end) -> extractMin -> set status IN_TREATMENT, record start time -> heapifyDown restores the heap -> show patient details, update dashboard -> End.

*Priority-update flow:* Start -> select patient and new level -> patient exists? (No: error) -> status WAITING? (No: error) -> level changed? (No: nothing to do) -> set new level -> look up index in position map -> heapifyUp; if it did not move, heapifyDown -> show old and new heap index -> End.

## 17. Implementation

| Class | Responsibility |
|---|---|
| `MinHeap<T>` | generic array-based min-heap with comparator, key extractor, position map, operation trace |
| `PatientPriorityQueue` | triage comparator + wrapper API over `MinHeap<Patient>` |
| `PatientRepository` | HashMap<String, Patient> + helpers describing the hash table |
| `PatientService` | validation, register/search/update/treat/discharge/delete, statistics, demo data |
| `PatientController` | REST endpoints under `/api` |
| `ApiExceptionHandler` | maps exceptions to HTTP 400/404/409/500 with JSON messages |
| static pages | dashboard, register, queue, patients, search, visualization, history, statistics |

The heap records a *trace* (list of steps and touched IDs) of its last operation, which the visualization page displays so that heapifyUp/Down can be seen step by step.

## 18. Complexity Analysis

| Operation | Data structure | Time | Space |
|---|---|---|---|
| Register (record) | HashMap | O(1) average | O(1) |
| Search by ID | HashMap | O(1) average, O(n) worst | O(1) |
| Delete patient | HashMap + Heap | O(1) + O(log n) | O(1) |
| Heap insert | Min-Heap | O(log n) | O(1) extra |
| Heap extractMin | Min-Heap | O(log n) | O(1) extra |
| Peek | Min-Heap | O(1) | O(1) |
| Priority update | position map + heap | O(log n) | O(1) |
| Show full ordered queue | copy + n extractions | O(n log n) | O(n) |
| Whole system | HashMap + Heap + position map | | O(n) |

**Why heap instead of sorting:** after each arrival or change a sorted list needs O(n log n) (or O(n) with insertion into a sorted array). The heap costs O(log n). For n = 10,000: about log2(10,000) ≈ 14 steps against ≈ 130,000 for a full sort.

**Amortized note:** the backing array doubles when full, so insertion is amortized O(log n).

## 19. Testing

Automated JUnit 5 tests:

| Area | Cases |
|---|---|
| MinHeap | insert/size; peek; extraction in ascending order; FIFO among equals; empty-heap errors; duplicate/null rejection; update up and down; remove from the middle; non-destructive ordered copy; clear; trace; 100,000-element test; random mix of insert/update/remove with heap-property and index-map checks |
| PriorityQueue | critical first; earlier arrival wins; sequence tie-break; critical beats earlier normal; re-prioritise up/down; remove; empty errors |
| HashMap repository | add/find/update/remove/exists; duplicate refused; null/missing; sorted `findAll`; 10,000 records |
| Service | register; ordering; FIFO; treat next; empty-queue error; search; priority change and invalid levels; non-existent patient; delete from heap and map; discharge rules; duplicate ID; 14 invalid-input cases; phone formats; filters; demo data; clear heap; reset; 5,000-patient run; statistics |
| REST (MockMvc) | 201/200/204 success codes; 400 field errors; 404; 409 duplicate / empty queue / wrong status; JSON shape |

Run with `mvn test`. In addition, the web interface was exercised in a headless browser: registration (valid, invalid and duplicate), queue order, heap tree and array, priority change through a heap node, hash lookup, treat-next, discharge, history filter, search, edit, delete, clear heap, empty-queue error, mobile layout and all navigation links, with no console errors.

## 20. Results

- With the 10 demo patients the queue order is **P001, P005, P010 (Critical), P003, P008 (Emergency), P004, P009 (Urgent), P006 (Semi-Urgent), P002, P007 (Normal)**: priority first, arrival time within the same level.
- A new Critical patient P011 registered later is placed 4th (after the three earlier criticals).
- Changing a patient from Normal to Critical moves its node up the heap by swapping with its parents (visible in the trace) without any sort.
- Stress test during development: 20,000 patients registered and then all treated in priority order in about 0.7 s on a normal laptop-class machine (JDK 21); the heap invariant and index map stayed correct through thousands of random updates and removals.
- All validation and error cases return clear messages (see API section of the README).

## 21. Advantages

- Always treats the most critical patient first, deterministic tie-breaking.
- Efficient: O(log n) updates, O(1) next-patient lookup, O(1) average search.
- Priority can change without rebuilding or sorting.
- Easy to demonstrate: visual heap and hash table, step trace, complexity table.
- No database or complicated frontend framework; simple to run.
- Clean layered code with unit tests.

## 22. Limitations

- Data is stored in memory and lost on restart.
- Starvation: low-priority patients may wait long if critical patients keep arriving (no aging).
- Single doctor/treatment pool: no rooms or per-doctor queues.
- No authentication or roles (the "authorized staff" rule is not enforced).
- The displayed full queue is produced in O(n log n) (suitable for hundreds or thousands of patients).

## 23. Future Enhancements

1. Persist data with H2/MySQL and reload the heap at startup.
2. Login with roles (nurse, doctor, admin).
3. Priority aging to avoid starvation.
4. Several doctors/rooms with one heap per department.
5. Live updates with WebSocket and SMS/email notifications.
6. Export reports to PDF/CSV and charts over time.
7. Bottom-up (Floyd) heap construction for bulk import in O(n).

## 24. Conclusion

The project shows how fundamental data structures solve a real-world scheduling problem. A custom min-heap provides the most urgent patient instantly and keeps insertion, removal and priority updates logarithmic; the priority queue adds a fair arrival-time rule; the HashMap provides constant-time record access. The visualization and tests demonstrate both correctness and efficiency, and the complexity analysis confirms why a heap is preferable to repeated sorting.

## 25. References

1. T. H. Cormen, C. E. Leiserson, R. L. Rivest, C. Stein, *Introduction to Algorithms*, 3rd ed., MIT Press: chapters on heapsort and priority queues (Ch. 6), hash tables (Ch. 11).
2. R. Sedgewick, K. Wayne, *Algorithms*, 4th ed., Addison-Wesley: Section 2.4 Priority Queues.
3. Oracle, *Java SE Documentation*: `java.util.HashMap`. https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/HashMap.html
4. Spring Boot Reference Documentation. https://docs.spring.io/spring-boot/
5. JUnit 5 User Guide. https://junit.org/junit5/docs/current/user-guide/
6. Emergency Severity Index (ESI) triage handbook, Agency for Healthcare Research and Quality (concept of five triage levels).
