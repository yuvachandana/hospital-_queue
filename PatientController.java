package com.hospital.queue.controller;

import com.hospital.queue.dto.DischargeRequest;
import com.hospital.queue.dto.HashMapSnapshot;
import com.hospital.queue.dto.HeapSnapshot;
import com.hospital.queue.dto.LookupResult;
import com.hospital.queue.dto.PatientRequest;
import com.hospital.queue.dto.PriorityChangeResult;
import com.hospital.queue.dto.PriorityRequest;
import com.hospital.queue.dto.QueueEntry;
import com.hospital.queue.dto.Statistics;
import com.hospital.queue.model.Patient;
import com.hospital.queue.service.PatientService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

/** REST API. The controller only translates HTTP <-> service calls; all logic is in PatientService. */
@RestController
@RequestMapping("/api")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    // ---------- patients ----------

    @GetMapping("/patients")
    public List<Patient> listPatients(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) String level,
                                      @RequestParam(required = false, name = "q") String text) {
        return service.search(status, level, text);
    }

    @PostMapping("/patients")
    public ResponseEntity<Patient> register(@RequestBody PatientRequest request) {
        Patient created = service.register(request);
        return ResponseEntity.created(URI.create("/api/patients/" + created.getId())).body(created);
    }

    @GetMapping("/patients/{id}")
    public Patient getPatient(@PathVariable String id) {
        return service.getPatient(id);
    }

    @PutMapping("/patients/{id}")
    public Patient updatePatient(@PathVariable String id, @RequestBody PatientRequest request) {
        return service.updateDetails(id, request);
    }

    @DeleteMapping("/patients/{id}")
    public ResponseEntity<Void> deletePatient(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/patients/{id}/priority")
    public PriorityChangeResult changePriority(@PathVariable String id, @RequestBody PriorityRequest request) {
        return service.changePriority(id, request == null ? null : request.emergencyLevel());
    }

    @PostMapping("/patients/{id}/discharge")
    public Patient discharge(@PathVariable String id, @RequestBody(required = false) DischargeRequest request) {
        return service.discharge(id, request);
    }

    // ---------- queue (heap) ----------

    @GetMapping("/queue")
    public List<QueueEntry> getQueue() {
        return service.getQueue();
    }

    @GetMapping("/queue/next")
    public Patient peekNext() {
        return service.peekNext();
    }

    @PostMapping("/queue/treat-next")
    public Patient treatNext() {
        return service.treatNext();
    }

    // ---------- statistics ----------

    @GetMapping("/statistics")
    public Statistics statistics() {
        return service.getStatistics();
    }

    // ---------- DSA visualization ----------

    @GetMapping("/heap")
    public HeapSnapshot heap() {
        return service.getHeapSnapshot();
    }

    @PostMapping("/heap/clear")
    public Map<String, Object> clearHeap() {
        int removed = service.clearHeap();
        return Map.of("removed", removed, "message", removed + " waiting patient(s) removed from the heap.");
    }

    @GetMapping("/hashmap")
    public HashMapSnapshot hashMap() {
        return service.getHashMapSnapshot();
    }

    @GetMapping("/hashmap/lookup/{id}")
    public LookupResult lookup(@PathVariable String id) {
        return service.lookup(id);
    }

    // ---------- demo / reset ----------

    @PostMapping("/demo/load")
    public Map<String, Object> loadDemo() {
        int added = service.loadDemoData();
        return Map.of("added", added,
                "message", added == 0 ? "Demo patients (P001-P010) already exist." : added + " demo patients registered.");
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        service.reset();
        return Map.of("message", "All data cleared.");
    }
}
