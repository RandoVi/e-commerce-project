package kood.eshop.admin.controller;

import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.admin.dto.RejectRequest;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.review.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminReviewControllerTest {

    @Mock
    private AdminDashboardService adminService;

    @Mock
    private ReviewService reviewService;

    @InjectMocks
    private AdminReviewController controller;

    public AdminReviewControllerTest() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getPendingReviews_returnsReviews() {
        when(adminService.getPendingReviews(0, 10))
                .thenReturn(new PaginatedResponse<>(Collections.emptyList(), 0, 0, 0, 10, true, true));
        ResponseEntity<?> response = controller.getPendingReviews(0, 10);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void approveReview_callsService() {
        doNothing().when(reviewService).approveReview(1L);
        ResponseEntity<?> response = controller.approveReview(1L);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(reviewService).approveReview(1L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectReview_callsService() {
        doNothing().when(reviewService).rejectReview(eq(1L), anyString());
        ResponseEntity<?> response = controller.rejectReview(1L, new RejectRequest("spam"));
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(reviewService).rejectReview(eq(1L), anyString());
    }
}
