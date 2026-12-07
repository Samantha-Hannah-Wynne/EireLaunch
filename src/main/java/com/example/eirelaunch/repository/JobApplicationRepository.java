package com.example.eirelaunch.repository;

import com.example.eirelaunch.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByStudentIdAndInternshipId(Long studentId, Long internshipId);
    boolean existsByInternshipId(Long internshipId);
    List<JobApplication> findByStudentIdOrderByAppliedAtDesc(Long studentId);
    List<JobApplication> findByInternshipIdOrderByAppliedAtDesc(Long internshipId);
}
