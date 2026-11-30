# Project Instructions (for students)

Hospital Emergency Patient Queue Management System. You do not need to know Spring Boot deeply: follow the steps in order.

---

## Part 1 — Software Installation

### 1.1 Java JDK (required)

Install **JDK 17** (long-term support). JDK 21 also works. Do **not** install only a "JRE", you need the JDK.

1. Go to https://adoptium.net and download **Temurin 17 (LTS)** for your operating system.
2. Run the installer. On Windows, tick **"Set JAVA_HOME variable"** and **"Add to PATH"**.
3. Open a **new** terminal (Command Prompt / PowerShell / Terminal) and check:

```bash
java -version
```

You should see `openjdk version "17..."` (or 21).

If `java` is "not recognized" (Windows): search "Edit the system environment variables" -> Environment Variables -> add the JDK `bin` folder (e.g. `C:\Program Files\Eclipse Adoptium\jdk-17...\bin`) to `Path`, then reopen the terminal.

### 1.2 IntelliJ IDEA or VS Code (pick one)

- **IntelliJ IDEA Community** (recommended, easiest): https://www.jetbrains.com/idea/download -> Community edition. It has Maven built in.
- **VS Code**: install it, then install the extension pack **"Extension Pack for Java"** and **"Spring Boot Extension Pack"**.

### 1.3 Maven

Maven downloads libraries and builds the project.

- If you use **IntelliJ**, you can skip installing Maven (it has a bundled one), but installing it lets you use the terminal commands below.
- Install: download "Binary zip" from https://maven.apache.org/download.cgi (version 3.9.x), unzip to e.g. `C:\apache-maven-3.9.x` (Windows) or `~/apache-maven-3.9.x` (Linux/Mac), and add its `bin` folder to `PATH`.
- Linux/Mac shortcut: `sudo apt install maven` or `brew install maven`.
- Check:

```bash
mvn -version
```

It must show Maven 3.6.3 or newer **and** a Java 17+ runtime.

### 1.4 Git (optional)

Only needed if you clone from GitHub: https://git-scm.com/downloads . Check with `git --version`. If you received the project as a ZIP/folder, skip Git.

---

## Part 2 — Project Setup

### 2.1 Get the project

- **ZIP / folder:** copy the `hospital-queue` folder to e.g. `C:\Projects\hospital-queue` or `~/projects/hospital-queue`.
- **Git:** `git clone <your-repository-url>` then `cd hospital-queue`.

### 2.2 Where each file goes

The folder must look exactly like this (the `pom.xml` must be in the top folder):

```
hospital-queue/
├── pom.xml
└── src/
    ├── main/java/com/hospital/queue/...      <- all .java files
    ├── main/resources/application.properties
    ├── main/resources/static/                <- .html files, css/, js/
    └── test/java/com/hospital/queue/...      <- JUnit tests
```

The `static` folder is served automatically by Spring Boot at `http://localhost:8080/`. You do **not** configure anything for the web pages.

### 2.3 Open and import Maven dependencies

**IntelliJ:** File -> Open -> select the `hospital-queue` folder (the one with `pom.xml`) -> "Open as Project" -> Trust. Wait for the progress bar at the bottom ("Resolving dependencies"). If a popup says *"Maven project needs to be imported"*, click **Load Maven Changes**. Set the SDK: File -> Project Structure -> Project -> SDK = JDK 17.

**VS Code:** File -> Open Folder -> `hospital-queue`. Accept "Import Java project". Wait for the Java extension to finish.

**Terminal (any editor):**

```bash
cd hospital-queue
mvn clean compile
```

The first run downloads about 50-100 MB, so you need internet. `BUILD SUCCESS` means all dependencies were imported.

### 2.4 Configuration

Everything is already configured in `src/main/resources/application.properties`. The only setting you might change is the port:

```properties
server.port=8080
```

No database, no MySQL, no extra installation.

---

## Part 3 — Running the Application

```bash
cd hospital-queue

mvn spring-boot:run

```
Wait until you see a line like:

```
Started HospitalQueueApplication in 2.4 seconds
```

Then open your browser (Chrome/Edge/Firefox) and go to:

```text
http://localhost:8080
```

In IntelliJ you can also open `HospitalQueueApplication.java` and click the green **Run** triangle next to `main`.

To stop the server press `Ctrl + C` in the terminal.

Other commands:

```bash
mvn test                                   # run the JUnit tests
mvn clean package                          # create target/hospital-queue-1.0.0.jar
java -jar target/hospital-queue-1.0.0.jar  # run the jar
```

> The data lives in memory. Restarting the application clears all patients; use **Load Demo Data** again.

---

## Part 4 — Testing the Application (demo sequence)

1. **Open the dashboard**: `http://localhost:8080`. All cards show 0 and the queue is empty.
2. **Load demo patients**: click **Load Demo Data** (left sidebar). A toast says "10 demo patients registered". Dashboard cards update (Waiting 10, Critical 3, Emergency 2).
3. **Open Emergency Queue** (sidebar).
4. **Show critical before normal**: order is `P001, P005, P010` (Critical) -> `P003, P008` (Emergency) -> `P004, P009` (Urgent) -> `P006` (Semi-Urgent) -> `P002, P007` (Normal). Point out that P010 arrived last of the criticals, so it is third (equal priority -> earlier arrival first).
5. **Register another Critical patient**: Register Patient -> ID `P011`, name, age 45, gender, phone `9811122233`, level Critical, symptoms -> Register. The success message shows its queue position: **#4**. It is Critical, so it jumps ahead of every Emergency/Urgent/Normal patient, but its arrival time is "now" (later than P001, P005 and P010), so it goes right after those three criticals.
6. **Show heap changes**: open **DSA Visualization**. The new node appears in the tree and in the array; the "Last operation" box lists the `insert` and any `heapify-up` swaps.
7. **Search a patient by ID**: Search Patient -> type `P003` -> Search. Details appear, and the right panel shows hash code, bucket and the O(1) lookup time.
8. **Update a patient's priority**: Emergency Queue -> row `P004` (Urgent) -> **Priority** -> Critical -> Update. The toast shows the heap index change. Or on the visualization page click the node.
9. **Treat the next patient**: Emergency Queue -> **Treat Next Patient**. A dialog shows the patient (P001). They move to "Currently in treatment". The heap lost its root and re-organised (see visualization trace: `extractMin`, `heapify-down`).
10. **Discharge and show history**: in "Currently in treatment" click **Discharge**, add notes -> Discharge. Open **Patient History** to see the completed patient; try the search box and level filter. Finish with **Statistics**.

Also try the error cases: register an empty form (field messages), register `P001` again (duplicate), click **Treat Next Patient** on an empty queue (error toast).

---

## Part 5 — DSA Demonstration (what to tell your professor)

**Heap.** "Here I am using a custom min-heap, stored in an array, to implement the priority queue. Each patient has an emergency priority from 1 to 5, where 1 is most critical. The heap keeps the most urgent patient at the root, so I can see who is next in O(1) and add or remove a patient in O(log n). I wrote insert, extractMin, heapifyUp and heapifyDown myself, I did not use Java's PriorityQueue."

**Priority Queue.** "The PatientPriorityQueue class sits on top of the heap and defines the triage rule: lowest priority number first; if two patients have the same priority, the one who arrived earlier goes first, so equal patients are treated first-come-first-served. A late critical patient still goes ahead of an early normal patient, which a normal queue cannot do."

**HashMap.** "Patient records are stored in a HashMap from Patient ID to the Patient object. Searching by ID hashes the key to a bucket, so lookup is average O(1) instead of scanning all patients, which would be O(n). The DSA Visualization page shows the hash code and bucket for each lookup."

**Priority update.** "When a patient's condition changes, I look the patient up in the HashMap, change the level, and the heap moves just that patient up or down. To find the patient inside the heap in O(1) the heap keeps its own index map, so the update costs O(log n). I do not re-sort the list."

**Big-O.** "Insert and extract are O(log n) because the tree height is log n and heapify moves along one path. Peek is O(1). HashMap operations are O(1) on average. Sorting the whole list after every change would cost O(n log n) each time, so for 10,000 patients the heap needs about 14 steps instead of about 130,000. Space is O(n)."

Show the **Complexity analysis** table at the bottom of the DSA Visualization page.

---

## Part 6 — Viva Questions and Answers

**1. What is a priority queue?**
A queue where each element has a priority and the element with the highest priority leaves first, not the one who came first.

**2. What is the difference between a Queue and a Priority Queue?**
A queue is FIFO (first in, first out). A priority queue serves by priority; arrival order only matters between equal priorities.

**3. Why did you use a heap?**
A heap gives the highest-priority element in O(1) and inserts/removes in O(log n). A sorted list would need O(n) per insert (or O(n log n) to re-sort); an unsorted list needs O(n) to find the most urgent.

**4. What type of heap did you use?**
A **min-heap**: the smallest priority number (1 = Critical) is at the root. Lower number means more urgent.

**5. What is the difference between a min-heap and a max-heap?**
In a min-heap every parent is smaller than or equal to its children (root = minimum). In a max-heap every parent is larger or equal (root = maximum). I chose min-heap because lower number = higher urgency; a max-heap would work if priorities were reversed.

**6. Why not use Java's PriorityQueue?**
The goal of the project is to demonstrate the data structure, so I implemented the array, heapifyUp and heapifyDown myself. Java's PriorityQueue also cannot update the priority of an element or remove an arbitrary element efficiently (both O(n)), while mine does it in O(log n).

**7. What is heapify?**
The procedure that restores the heap order after a change. **heapifyUp** moves an element up while it is more urgent than its parent; **heapifyDown** moves it down while a child is more urgent.

**8. How is the heap stored?**
In an array. For index i: parent = (i-1)/2, left child = 2i+1, right child = 2i+2. No pointers are needed because the tree is complete.

**9. What is the time complexity of insertion?**
O(log n): the new element is placed at the end and moves up at most the height of the tree, which is log n.

**10. What is the time complexity of deletion (extraction)?**
O(log n) for extractMin: move the last element to the root and sink it at most log n levels. Deleting an arbitrary patient is also O(log n) because of the position index.

**11. What is the time complexity of peek?**
O(1): the answer is the root, array index 0.

**12. Why HashMap?**
To find a patient by ID instantly. Without it I would scan the heap or a list in O(n).

**13. How does a HashMap work internally?**
It computes `hashCode()` of the key, spreads the bits, takes `hash & (capacity-1)` to pick a bucket in an array, and stores the entry there. To search, it recomputes the bucket and compares keys in that bucket only. It resizes (doubles) when more than 75% full.

**14. Why is HashMap lookup O(1) on average?**
Computing the hash and indexing an array are constant-time, and with a good hash function and resizing each bucket holds only a few entries, so the work does not grow with n.

**15. What is a collision in a HashMap?**
Two different keys land in the same bucket. Java handles it by chaining entries in a linked list (converted to a balanced tree when long). Many collisions make lookup slower, up to O(n) in the worst case.

**16. What happens when two patients have the same priority?**
The earlier arrival time goes first (first come, first served). If the arrival time is also equal, the lower registration sequence number decides, so the result is deterministic.

**17. How do you update a patient's priority?**
Find the patient in the HashMap (O(1)), change the level, look up its heap index in the position map (O(1)), then heapifyUp if it became more urgent or heapifyDown if less urgent: O(log n) in total. No sorting.

**18. What happens if the queue is empty?**
Treat-next and peek throw `EmptyQueueException`, and the API returns HTTP 409 with the message "The emergency queue is empty - there is no patient to treat". The UI shows an error toast and disables the button.

**19. Why is the heap faster than sorting the list every time?**
Sorting is O(n log n) per update; the heap update is O(log n). For n = 10,000: about 130,000 steps vs about 14.

**20. Is the displayed queue sorted?**
It is produced by copying the heap and extracting repeatedly (O(n log n)), only for display. The real treatment decision always uses the heap root. The raw heap array is shown on the visualization page and is *not* sorted.

**21. Is a heap array sorted?**
No. It only guarantees parent <= children. Siblings and cousins can be in any order.

**22. What is the height of a heap with n nodes?**
floor(log2 n) + 1 levels (log n edges). This is why operations are O(log n).

**23. What is the space complexity?**
O(n): one Patient object per patient, referenced by the HashMap and the heap, plus an O(n) position map.

**24. Why did you add a position map (HashMap) inside the heap?**
A heap can only find an element by scanning (O(n)). The map `patientId -> heap index`, updated on every swap, lets me find it in O(1) so updating or removing a patient is O(log n).

**25. How do you build the heap from n elements?**
I insert one by one (O(n log n)). Floyd's bottom-up build-heap can do it in O(n), but patients arrive one at a time here, so insert is the natural operation.

**26. Which sorting algorithm is related to the heap?**
Heap sort: build a heap, then extract the root repeatedly: O(n log n). My queue display uses the same idea on a copy.

**27. Is the system thread-safe?**
The service methods are `synchronized`, so concurrent requests cannot corrupt the heap or the map. (Plain HashMap and my heap are not thread-safe by themselves.)

**28. What are the limitations of your priority queue?**
Starvation: a low-priority patient could wait very long if critical patients keep arriving. A fix is "aging" (raise priority with waiting time). Data is also lost on restart because it is in memory.

**29. How did you validate input?**
In `PatientService.validate()`: ID pattern, non-empty name, age 0-120, phone 10-13 digits, gender, level, symptoms, arrival time not in the future, duplicate ID check. Errors return HTTP 400/409 with a message per field.

**30. Why REST, and what do the status codes mean?**
REST separates frontend and backend with JSON over HTTP. 200/201 success, 204 deleted, 400 invalid input, 404 not found, 409 conflict (duplicate or empty queue or wrong status).

**31. Where is the business logic and why?**
In `PatientService`. The controller only translates HTTP to method calls, and the DSA classes know nothing about HTTP, so they are easy to unit test.

**32. Can this be a stack or an ordinary list instead?**
A stack is LIFO and a list needs O(n) search/insert for ordering; neither fits "always serve the most urgent". Heap is the standard structure for priority queues.

**33. How did you test it?**
JUnit tests for the heap (order, FIFO ties, update, remove, empty, 100,000 elements, random operations that re-check the heap property), the queue, the HashMap repository, the service (validation, flow) and the REST layer.

**34. What real-world systems use this idea?**
Hospital triage, CPU/process scheduling, Dijkstra's shortest path, network packet scheduling, event simulation.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `'mvn' is not recognized` | Maven `bin` folder is not in `PATH`; add it and open a **new** terminal. Or run from IntelliJ's Maven panel. |
| `'java' is not recognized` | JDK not installed or not on `PATH`/`JAVA_HOME`. Re-run the installer with "Add to PATH". |
| `release version 17 not supported` / `invalid target release` | You are running Java older than 17. Install JDK 17+ and set `JAVA_HOME` to it. Check with `mvn -version`. |
| `Port 8080 was already in use` | Close the other program or run with `-Dspring-boot.run.arguments=--server.port=9090` and open `localhost:9090`. |
| Maven cannot download dependencies / `Could not transfer artifact` | Check internet, VPN or proxy. Retry `mvn clean compile -U`. On a college network ask for the proxy or use a hotspot. |
| IntelliJ shows red imports / "Cannot resolve symbol" | Right-click `pom.xml` -> Maven -> **Reload project**. Make sure SDK is JDK 17+. |
| Page loads but shows "Cannot reach the server" | The application is not running, or you opened the HTML file directly. Always use `http://localhost:8080`. |
| Blank/old page after changes | Hard refresh with `Ctrl + Shift + R`. |
| Queue empty after restart | Data is in memory by design. Click **Load Demo Data**. |
| `404` on `/api/...` | Check spelling; paths start with `/api/`, e.g. `/api/queue`. |
| Tests fail with `Port`/context errors | Stop the running application first or run `mvn test` in a fresh terminal. |
