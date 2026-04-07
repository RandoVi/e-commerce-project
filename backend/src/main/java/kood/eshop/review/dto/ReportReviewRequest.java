package kood.eshop.review.dto;

import jakarta.validation.constraints.Size;

public class ReportReviewRequest {

    @Size(max = 300, message = "Report reason must not exceed 300 characters")
    public String reason;
}
