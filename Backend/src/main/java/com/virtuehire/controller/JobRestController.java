package com.virtuehire.controller;

import com.virtuehire.model.JobPost;
import com.virtuehire.repository.JobPostRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobRestController {

    private final JobPostRepository jobPostRepository;

    public JobRestController(JobPostRepository jobPostRepository) {
        this.jobPostRepository = jobPostRepository;
    }

    @GetMapping
    public ResponseEntity<?> listJobs() {
        return ResponseEntity.ok(jobPostRepository.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping
    public ResponseEntity<?> createJob(@RequestBody JobPost jobPost, HttpSession session) {
        if (!"HR".equalsIgnoreCase(String.valueOf(session.getAttribute("role")))) {
            return ResponseEntity.status(403).body(Map.of("error", "Only HR users can publish jobs"));
        }

        if (isBlank(jobPost.getTitle()) || isBlank(jobPost.getCompany())
                || isBlank(jobPost.getLocation()) || isBlank(jobPost.getDescription())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Title, company, location, and description are required"
            ));
        }

        jobPost.setId(null);
        return ResponseEntity.ok(jobPostRepository.save(jobPost));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateJob(@PathVariable Long id, @RequestBody JobPost payload, HttpSession session) {
        if (!"HR".equalsIgnoreCase(String.valueOf(session.getAttribute("role")))) {
            return ResponseEntity.status(403).body(Map.of("error", "Only HR users can update jobs"));
        }

        return jobPostRepository.findById(id)
                .map(job -> {
                    job.setTitle(payload.getTitle());
                    job.setCompany(payload.getCompany());
                    job.setLocation(payload.getLocation());
                    job.setType(payload.getType());
                    job.setSalary(payload.getSalary());
                    job.setExperience(payload.getExperience());
                    job.setSkills(payload.getSkills());
                    job.setDescription(payload.getDescription());
                    if (!isBlank(payload.getStatus())) {
                        job.setStatus(payload.getStatus());
                    }
                    return ResponseEntity.ok(jobPostRepository.save(job));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> payload,
            HttpSession session) {
        if (!"HR".equalsIgnoreCase(String.valueOf(session.getAttribute("role")))) {
            return ResponseEntity.status(403).body(Map.of("error", "Only HR users can update jobs"));
        }

        String status = payload.get("status");
        if (!"open".equals(status) && !"paused".equals(status) && !"closed".equals(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid job status"));
        }

        return jobPostRepository.findById(id)
                .map(job -> {
                    job.setStatus(status);
                    return ResponseEntity.ok(jobPostRepository.save(job));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteJob(@PathVariable Long id, HttpSession session) {
        if (!"HR".equalsIgnoreCase(String.valueOf(session.getAttribute("role")))) {
            return ResponseEntity.status(403).body(Map.of("error", "Only HR users can delete jobs"));
        }

        if (!jobPostRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        jobPostRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
