# Demonstration Script (5-7 minutes)

Goal: spend most of the time on the **data structures**, not the screens. Start the app before the demo (`mvn spring-boot:run`), open `http://localhost:8080` and make sure the system is empty (use **Reset System** if needed). Keep a second tab on the DSA Visualization page. Open `MinHeap.java` in your editor in a third window.

---

### 0:00 - 0:30  Introduction (Dashboard)

**Click:** nothing yet, show the empty dashboard.
**Say:** "This is a Hospital Emergency Patient Queue. In an emergency room the most critical patient must be treated first, not the one who arrived first. I solve this with three data structures: a custom min-heap, a priority queue built on it, and a HashMap for patient records. I implemented the heap myself, without Java's PriorityQueue."

### 0:30 - 1:15  Load data and show the order (Emergency Queue)

**Click:** sidebar **Load Demo Data** -> **Emergency Queue**.
**Say:** "I loaded 10 patients in a mixed order. Look at the queue: P001, P005, P010 are Critical, then Emergency, Urgent, Semi-Urgent and Normal last. P002 arrived early but is Normal, so it is near the end. Among the three criticals, P001 arrived first, so it is first: same priority means first come, first served."
**Point at:** the note "Order = priority, then earlier arrival" and the Priority column.

### 1:15 - 3:00  The heap (DSA Visualization) - the main part

**Click:** **DSA Visualization**.
**Say:** "This is the real heap, drawn from the actual array in the backend. The root P001 is the most urgent. In the array below, parent of index i is (i-1)/2 and children are 2i+1 and 2i+2. The array is not sorted. It only guarantees that each parent is more urgent than its children, and that is enough to know the next patient in O(1)."

**Click:** **Peek**.
**Say:** "Peek just reads the root: O(1), nothing changes."

**Click:** **Insert Patient**, enter ID `P011`, a name, age 45, Male, phone `9811122233`, level **Critical**, symptoms, **Insert**.
**Say:** "Insert places the patient at the end of the array and runs heapifyUp. The log on the left shows each comparison and swap. It is O(log n) because the tree has only log n levels."
**Point at:** highlighted nodes and the "Last operation" steps.

**Click:** on the **P002** node (Normal) -> choose **Critical** -> **Update priority**.
**Say:** "The patient's condition got worse. I do not re-sort the list. The heap finds the patient by an index map and moves only that node up with heapifyUp: O(log n). Watch the trace: P002 swaps with its parents until it reaches the right place."

**Click:** **Extract Highest Priority**.
**Say:** "Extract removes the root, moves the last element to the top and runs heapifyDown, swapping with the more urgent child each time: O(log n). The patient is now IN TREATMENT."

**Switch to the code (30 seconds):** show `heapifyUp` and `heapifyDown` in `MinHeap.java`.
**Say:** "Here are my own heapifyUp and heapifyDown. Every swap also updates a HashMap from ID to array index, which is what makes update and removal O(log n)."

### 3:00 - 4:15  The HashMap

**Stay on** the visualization page, scroll to **HashMap**.
**Click:** type `P003` in the lookup box -> **Lookup**.
**Say:** "Patient records live in a HashMap, Patient ID to Patient object. The ID is hashed to a bucket number, and only that bucket is checked. That is average O(1): the same speed with 10 or 10,000 patients. Without it I would scan all patients, O(n)."
**Click:** lookup `ZZZ9` -> "Not found".
**Say:** "A missing key is also answered in one bucket check."
**Optional:** open **Search Patient**, search `P003`, show the full record and the hash steps.

### 4:15 - 5:15  Treat Next and workflow

**Click:** **Emergency Queue** -> **Treat Next Patient**.
**Say:** "Treat Next Patient calls extractMin on the heap, so the answer comes from the heap, not from sorting. The dialog shows the selected patient, who is now in the Currently-in-treatment table."
**Click:** **Discharge** on that patient, type a short note, **Discharge** -> **Patient History**.
**Say:** "Discharge completes the visit. History supports search and filter by level."

### 5:15 - 6:15  Complexity and why a heap

**Click:** DSA Visualization -> scroll to **Complexity analysis**.
**Say:** "Insert and extract are O(log n), peek is O(1), HashMap search is O(1) on average. If I sorted the whole list after every change it would be O(n log n) each time. For 10,000 waiting patients the heap needs about 14 steps and sorting about 130,000. Space is O(n)."

### 6:15 - 6:45  Validation and robustness (optional if time)

**Click:** **Register Patient** -> **Register** with an empty form.
**Say:** "Input is validated on the server: empty name, invalid age, bad phone, duplicate IDs, missing level. Treating an empty queue returns a clear error instead of crashing."

### 6:45 - 7:00  Close

**Say:** "To summarize: a custom min-heap gives the most urgent patient in O(1) and updates in O(log n); the priority queue adds the arrival-time rule; the HashMap gives instant lookup by ID. Together they solve a real triage problem efficiently. Thank you, I am happy to answer questions."

---

### If something goes wrong

- Queue looks empty: click **Load Demo Data** again.
- Page shows "Cannot reach the server": the Spring application stopped; restart `mvn spring-boot:run`.
- Duplicate-ID error when inserting: use a new ID such as `P012`.
- Out of time: skip Search, History and the validation part; keep Insert, Update priority, Extract and the complexity table.
