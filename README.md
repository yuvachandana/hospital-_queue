# Hospital Emergency Patient Queue Management System

A Data Structures & Algorithms academic project. An emergency department registers patients and always treats the **most critical patient first**. The ordering is done by a **hand-written Min-Heap** wrapped in a **custom Priority Queue**, and patient records are kept in a **HashMap**. Java's built-in `PriorityQueue` is **not** used anywhere.

## Features

- Dashboard with live counts (total, waiting, critical, emergency, in treatment, completed)
- Register patient with full server-side validation
- Emergency queue ordered by the heap (priority, then earlier arrival)
- **Treat Next Patient** (heap `extractMin`, O(log n))
- Search by Patient ID (HashMap lookup, average O(1)) with the hash/bucket steps shown
- Update priority (patient is re-positioned inside the heap, never re-sorted)
- Edit, remove/delete, discharge; Patient History with search and filter
- Statistics page (counts by level, status split, average waiting time)
- **DSA Visualization**: live heap tree + heap array + operation trace, HashMap table + lookup demo, pipeline diagram, complexity table
- "Load Demo Data" (10 patients) and "Reset System"
- Responsive layout (sidebar collapses on phones), toasts, modals, status/priority badges

## Technologies

| Part | Technology |
|---|---|
| Backend | Java 17+, Spring Boot 3.3.5, Maven, REST |
| Frontend | HTML5, CSS3, plain JavaScript (no frameworks) |
| Storage | In-memory (HashMap + Heap). No database needed |
| Tests | JUnit 5, Spring MockMvc |

## DSA used

| Structure | Where | Purpose |
|---|---|---|
| Custom **Min-Heap** (array based) | `dsa/MinHeap.java` | keeps the most urgent patient at the root |
| Custom **Priority Queue** | `dsa/PatientPriorityQueue.java` | triage ordering rule on top of the heap |
| **HashMap** | `repository/PatientRepository.java` | Patient ID -> Patient record |
| Position map (HashMap inside the heap) | `MinHeap.positionByKey` | find a patient's heap index in O(1) so priority updates cost O(log n) |

**Priority levels** (lower number = more urgent): Critical 1, Emergency 2, Urgent 3, Semi-Urgent 4, Normal 5.
**Tie-breaks:** same priority -> earlier arrival time first -> lower registration sequence.

## Architecture

```
Browser (HTML/CSS/JS)  --JSON/REST-->  PatientController
                                           |
                                       PatientService   (validation + business rules)
                                        /          \
                        PatientRepository          PatientPriorityQueue
                        (HashMap: ID->Patient)     (uses MinHeap<Patient>)
```

`Patient` objects are shared by the HashMap and the heap (no duplicate data).

## Folder structure

```
hospital-queue/
├── pom.xml
├── README.md  PROJECT_INSTRUCTIONS.md  PROJECT_REPORT.md
├── PRESENTATION_CONTENT.md  DEMO_SCRIPT.md
└── src/
    ├── main/
    │   ├── java/com/hospital/queue/
    │   │   ├── HospitalQueueApplication.java
    │   │   ├── controller/PatientController.java
    │   │   ├── service/PatientService.java
    │   │   ├── model/        Patient, EmergencyLevel, PatientStatus
    │   │   ├── dsa/          MinHeap, PatientPriorityQueue
    │   │   ├── repository/   PatientRepository
    │   │   ├── dto/          request/response records
    │   │   └── exception/    custom exceptions + ApiExceptionHandler
    │   └── resources/
    │       ├── application.properties
    │       └── static/       index, register, queue, patients, search,
    │                         visualization, history, statistics (.html)
    │                         css/style.css   js/*.js
    └── test/java/com/hospital/queue/
        ├── dsa/         MinHeapTest, PatientPriorityQueueTest, PatientRepositoryTest
        ├── service/     PatientServiceTest
        └── controller/  PatientControllerTest
```

## Requirements

- **JDK 17 or newer** (17 LTS recommended; 21 also works)
- **Maven 3.6.3+** (3.9.x recommended), or use the Maven bundled with IntelliJ IDEA
- Internet on the first build so Maven can download Spring Boot
- Any modern browser

## Run it

```bash
cd hospital-queue
mvn spring-boot:run
```

Open **http://localhost:8080** and click **Load Demo Data** in the sidebar.

Other commands:

```bash
mvn test                                   # run all JUnit tests
mvn clean package                          # build target/hospital-queue-1.0.0.jar
java -jar target/hospital-queue-1.0.0.jar  # run the jar
```

Port 8080 busy? Run `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090`.

## API documentation

Base URL `http://localhost:8080/api`. Errors always look like
`{"timestamp":"...","status":400,"error":"Bad Request","message":"...","errors":{"field":"message"}}`.

| Method | Path | Description | Success | Errors |
|---|---|---|---|---|
| GET | `/patients?status=&level=&q=` | list / filter patients | 200 | 400 bad filter |
| POST | `/patients` | register patient | 201 | 400 validation, 409 duplicate ID |
| GET | `/patients/{id}` | get one (HashMap) | 200 | 404 |
| PUT | `/patients/{id}` | edit details | 200 | 400, 404 |
| DELETE | `/patients/{id}` | delete patient (also leaves the heap) | 204 | 404 |
| PUT | `/patients/{id}/priority` | body `{"emergencyLevel":"CRITICAL"}`, re-heapify | 200 | 400, 404, 409 not waiting |
| POST | `/patients/{id}/discharge` | optional body `{"treatmentNotes","assignedDoctor"}` | 200 | 404, 409 wrong status |
| GET | `/queue` | waiting queue in treatment order | 200 | |
| GET | `/queue/next` | peek at heap root | 200 | 409 queue empty |
| POST | `/queue/treat-next` | extract highest priority, mark IN_TREATMENT | 200 | 409 queue empty |
| GET | `/statistics` | dashboard/statistics numbers | 200 | |
| GET | `/heap` | heap array, indexes, last operation trace | 200 | |
| POST | `/heap/clear` | remove all waiting patients | 200 | |
| GET | `/hashmap` | table description (bucket, hash) | 200 | |
| GET | `/hashmap/lookup/{id}` | lookup with hash steps and timing | 200 | 400 blank id |
| POST | `/demo/load` | register 10 demo patients | 200 | |
| POST | `/reset` | clear everything | 200 | |

Example:

```bash
curl -X POST localhost:8080/api/patients -H "Content-Type: application/json" -d '{
  "id":"P011","name":"Ravi Kumar","age":45,"gender":"Male","phone":"9811122233",
  "emergencyLevel":"CRITICAL","symptoms":"Heavy bleeding"}'
```

## DSA explanation

**Min-Heap.** A complete binary tree stored in an array. For index `i`: parent `(i-1)/2`, children `2i+1` and `2i+2`. Every parent is "smaller" (more urgent) than its children, so the root (index 0) is always the next patient.

- `insert`: put at the end, **heapifyUp** while more urgent than the parent.
- `extractMin`: take the root, move the last element to the root, **heapifyDown** by swapping with the more urgent child.
- `update`: after a priority change, move the element up or down.
- `removeByKey`: replace by the last element, then up or down.

**Priority Queue.** An abstract data type: "always give me the most urgent element". The heap is its implementation. A normal FIFO queue only knows arrival order, so a critical patient would wait behind a normal one.

**HashMap.** Patient ID -> record. The key is hashed to a bucket, so a lookup does not scan the list: average O(1).

**Why not sort every time?** Sorting costs O(n log n) per change; the heap repairs itself locally in O(log n) and answers "who is next?" in O(1).

## Complexity analysis

| Operation | Data structure | Time |
|---|---|---|
| Patient insertion (record) | HashMap | average O(1) |
| Patient search by ID | HashMap | average O(1) (worst O(n) in theory) |
| Patient deletion | HashMap + Heap | O(1) + O(log n) |
| Heap insertion | Min-Heap | O(log n) |
| Heap extraction (treat next) | Min-Heap | O(log n) |
| Peek | Min-Heap | O(1) |
| Priority update | HashMap + position map + Heap | O(log n) |
| Display whole ordered queue | copy of heap, n extractions | O(n log n) (display only) |
| Space | HashMap + Heap + position map | O(n) |

## Screenshots

Add your own screenshots here after running the project:

- `docs/dashboard.png` — Dashboard
- `docs/queue.png` — Emergency Queue
- `docs/visualization.png` — DSA Visualization (heap tree)
- `docs/register.png` — Register Patient
- `docs/statistics.png` — Statistics

## Future enhancements

Persistence with H2/MySQL, login and roles (doctor/nurse), automatic priority aging so long-waiting patients are not starved, multiple doctors/rooms, WebSocket live updates, SMS notification, export to PDF/CSV.
