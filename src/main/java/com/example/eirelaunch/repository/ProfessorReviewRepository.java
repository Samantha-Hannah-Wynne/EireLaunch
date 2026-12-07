package com.example.eirelaunch.repository;

import com.example.eirelaunch.model.ProfessorReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfessorReviewRepository extends JpaRepository<ProfessorReview, Long> {

    boolean existsByStudentIdAndLecturerId(Long studentId, Long lecturerId);

    List<ProfessorReview> findByStudentIdOrderByRequestedAtDesc(Long studentId);

    List<ProfessorReview> findByStudentIdAndRatingIsNotNullOrderByReviewedAtDesc(Long studentId);

    List<ProfessorReview> findByLecturerIdAndRatingIsNullOrderByRequestedAtDesc(Long lecturerId);

    List<ProfessorReview> findByLecturerIdAndRatingIsNotNullOrderByReviewedAtDesc(Long lecturerId);
}
