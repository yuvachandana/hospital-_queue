# Presentation Content (15 slides)

Each slide: **title**, bullets to put on the slide, the **visual** to show, and what to **say**. Keep slides light: at most 4-5 bullets, large font.

---

## Slide 1 - Title

- Hospital Emergency Patient Queue Management System
- DSA Project: Heap, Priority Queue and HashMap
- Your name, roll number, guide, college, year

**Visual:** project logo (red cross) and a screenshot of the dashboard behind the title.
**Say:** "Good morning. My project manages an emergency room queue so that the most critical patient is always treated first, using a custom heap, a priority queue and a HashMap."

## Slide 2 - Problem Statement

- Emergency rooms receive patients with different severity
- First-come-first-served makes critical patients wait
- Re-sorting the list after every change is slow
- Finding a patient in a long list is slow

**Visual:** two queues side by side: a normal queue (critical patient at the back) vs priority queue (critical at the front).
**Say:** "In a normal queue a heart-attack patient who arrives last waits behind a patient with a cold. That is unacceptable, and manually re-ordering is slow and error-prone."

## Slide 3 - Objectives

- Implement a min-heap from scratch
- Build a priority queue with arrival-time tie-break
- Use a HashMap for instant patient lookup
- Update priority without sorting
- Visualize the structures and analyse complexity

**Visual:** checklist icons.
**Say:** "The main goal is DSA: I implemented the structures myself and show their complexity, not just a CRUD application."

## Slide 4 - Existing System

- Paper registers / token numbers
- FIFO queue or an ArrayList sorted again and again
- Nurse decides manually
- No statistics, no history

**Visual:** photo or icon of a paper register and a simple FIFO diagram.
**Say:** "Small clinics use tokens or lists. Sorting a list is O(n log n) for each change, and searching a register is O(n)."

## Slide 5 - Proposed System

- Patients stored in HashMap by ID
- Waiting patients ordered in a min-heap
- "Treat Next" = extractMin
- Priority change = heapify, no sort
- Web dashboard + DSA visualization

**Visual:** pipeline: Registration -> HashMap -> Priority -> Priority Queue -> Heap -> Treatment (the diagram from the DSA Visualization page).
**Say:** "Every patient goes into the HashMap for fast lookup and into the heap for ordering. The heap root is always the next patient."

## Slide 6 - System Architecture

- Browser (HTML, CSS, JavaScript)
- REST API: Spring Boot controller
- Service: validation and rules
- DSA layer: MinHeap, PriorityQueue, HashMap repository
- In-memory, no database

**Visual:** layered architecture box diagram (from README).
**Say:** "The frontend calls a REST API. The service holds the logic. The DSA classes know nothing about HTTP, so they are easy to test."

## Slide 7 - DSA Used

- Min-Heap (array based, written by me)
- Priority Queue (on top of the heap)
- HashMap (Patient ID -> Patient)
- Position map (ID -> heap index)

**Visual:** table of structure / purpose / key operation.
**Say:** "Four structures cooperate. The position map is a small extra that lets me find a patient inside the heap in O(1)."

## Slide 8 - Heap Implementation

- Array: parent (i-1)/2, children 2i+1, 2i+2
- insert: add at end + heapifyUp
- extractMin: move last to root + heapifyDown
- update: heapifyUp or heapifyDown
- Priority 1 = Critical (min-heap)

**Visual:** heap tree with the array under it (screenshot of the DSA Visualization page) and a code snippet of `heapifyUp`.
**Say:** "The heap is a complete tree stored in an array. A parent is always more urgent than its children, so the root is the next patient. Insert bubbles up, extract sinks down, both along one path of length log n."

## Slide 9 - Priority Queue

- Order: priority -> arrival time -> sequence
- Late critical beats early normal
- Same priority: first come first served
- Update: Urgent -> Critical moves the patient up

**Visual:** example list: P001, P005, P010 (Critical), P003 (Emergency)... with arrows; plus a before/after of a priority update in the heap.
**Say:** "The comparator has three rules. This is the difference between a queue and a priority queue: urgency first, arrival time second."

## Slide 10 - HashMap

- Key = Patient ID, value = Patient record
- hashCode -> bucket -> compare keys
- Average O(1) add, find, update, remove
- Collisions: chaining (worst case O(n))

**Visual:** hash table diagram with buckets and a lookup arrow, or the HashMap table screenshot with the lookup steps.
**Say:** "The ID is hashed to a bucket, so searching 10 or 10,000 patients takes about the same time. Without it I would scan the list."

## Slide 11 - Application UI

- Dashboard, Register, Queue, All Patients
- Search, History, Statistics
- DSA Visualization page
- Responsive, toasts, status/priority badges

**Visual:** 3-4 screenshots: dashboard, queue, visualization, mobile.
**Say:** "The interface looks like a real emergency system, but every screen exists to show the data structures at work. Here is the live heap."

## Slide 12 - Results

- Demo order: P001, P005, P010 (Critical) ... P002, P007 (Normal)
- Priority change moves only one node (shown in the trace)
- 20,000 patients registered and treated in about 0.7 s
- Unit tests: heap, queue, HashMap, service, REST

**Visual:** screenshot of the queue and the heap trace; test result summary (`mvn test` output with all green).
**Say:** "The results confirm correct ordering, correct updates, and good performance even with tens of thousands of patients."

## Slide 13 - Complexity Analysis

| Operation | Complexity |
|---|---|
| HashMap search | average O(1) |
| Heap insert | O(log n) |
| Heap extract | O(log n) |
| Peek | O(1) |
| Priority update | O(log n) |
| Space | O(n) |

**Visual:** the table and a small chart: n = 10,000 -> heap about 14 steps vs sort about 130,000.
**Say:** "Sorting after every change costs O(n log n). The heap needs only log n steps. That is why a heap is the right structure here."

## Slide 14 - Future Scope

- Database persistence (H2 / MySQL)
- Login and roles
- Priority aging against starvation
- Multiple doctors and rooms
- Live updates (WebSocket), SMS alerts

**Visual:** roadmap arrows.
**Say:** "Limitations: data is in memory and low priority patients can starve. These are natural next steps."

## Slide 15 - Conclusion

- Custom heap + priority queue + HashMap solve a real triage problem
- Most critical patient first, fair tie-break
- Efficient operations proven by analysis and tests
- Thank you / Questions

**Visual:** final screenshot of the DSA Visualization page.
**Say:** "In summary, the right data structure turns a safety-critical problem into O(log n) operations. Thank you; I am ready for your questions."
