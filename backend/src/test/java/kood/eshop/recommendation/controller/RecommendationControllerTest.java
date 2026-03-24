package kood.eshop.recommendation.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.eshop.recommendation.dto.RecommendationRequest;
import kood.eshop.recommendation.service.RecommendationService;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.service.JwtService;
import kood.security.ratelimit.RateLimitService;
import kood.security.ratelimit.RateLimitingService;

import java.util.ArrayList;
import java.util.Objects;

@SuppressWarnings("null")
@WebMvcTest(RecommendationController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("Recommendation Controller Tests")
public class RecommendationControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private RecommendationService recommendationService;

        @MockitoBean
        private JwtService jwtService;

        @MockitoBean
        private UserRepository userRepository;

        @MockitoBean
        private RateLimitService rateLimitService;

        @MockitoBean
        private RateLimitingService rateLimitingService;

        @Test
        @DisplayName("Should return 200 for cart recommendations")
        void testGetCartRecommendations_Success() throws Exception {
                RecommendationRequest request = new RecommendationRequest();
                request.setCartProductIds(new ArrayList<>());
                request.setLimit(5);

                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(post("/api/recommendations/cart")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should return 200 for product recommendations")
        void testGetProductRecommendations_Success() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(get("/api/recommendations/product/1")
                                .param("limit", "5")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should support default limit for product recommendations")
        void testGetProductRecommendations_DefaultLimit() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(get("/api/recommendations/product/1")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should return 200 for user history recommendations")
        void testGetUserHistoryRecommendations_Success() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(get("/api/recommendations/user/1")
                                .param("limit", "5")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should return 200 for trending recommendations")
        void testGetTrendingRecommendations_Success() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(get("/api/recommendations/trending")
                                .param("limit", "5")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should support default limit for trending")
        void testGetTrendingRecommendations_DefaultLimit() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenReturn(new ArrayList<>());

                mockMvc.perform(get("/api/recommendations/trending")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should handle service exceptions gracefully")
        void testCartRecommendations_ServiceError() throws Exception {
                RecommendationRequest request = new RecommendationRequest();
                request.setCartProductIds(new ArrayList<>());

                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenThrow(new RuntimeException("Service error"));

                mockMvc.perform(post("/api/recommendations/cart")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isInternalServerError())
                                .andExpect(jsonPath("$.error").exists());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should handle product recommendations service errors")
        void testProductRecommendations_ServiceError() throws Exception {
                when(recommendationService.getRecommendations(any(RecommendationRequest.class)))
                                .thenThrow(new RuntimeException("Service error"));

                mockMvc.perform(get("/api/recommendations/product/1")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isInternalServerError())
                                .andExpect(jsonPath("$.error").exists());

                verify(recommendationService, times(1)).getRecommendations(any(RecommendationRequest.class));
        }

        @Test
        @DisplayName("Should provide health check endpoint")
        void testHealth_Success() throws Exception {
                mockMvc.perform(get("/api/recommendations/health")
                                .with(Objects.requireNonNull(csrf())))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("healthy"))
                                .andExpect(jsonPath("$.service").value("RecommendationService"));
        }
}
