package com.example.eirelaunch.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReviewSubmissionForm {

    @NotNull(message = "Choose a star rating from 1 to 5.")
    @Min(value = 1, message = "Choose a star rating from 1 to 5.")
    @Max(value = 5, message = "Choose a star rating from 1 to 5.")
    private Integer rating;

    @NotBlank(message = "Write a short review for this student.")
    @Size(max = 2000, message = "Keep your review under 2000 characters.")
    private String comment;

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment == null ? null : comment.strip();
    }
}
