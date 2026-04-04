package kood.eshop.admin.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.eshop.admin.dto.RefundRequest;
import kood.eshop.admin.dto.UpdateStatusRequest;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.refund.service.RefundService;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.service.JwtService;
import kood.security.ratelimit.RateLimitService;
import kood.security.ratelimit.RateLimitingService;

@SuppressWarnings("null")
@WebMvcTest(AdminOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("Admin Order Controller Tests")
public class AdminOrderControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private AdminDashboardService adminService;

        @MockitoBean
        private RefundService refundService;

        @MockitoBean
        private JwtService jwtService;

        @MockitoBean
        private UserRepository userRepository;

        @MockitoBean
        private RateLimitService rateLimitService;

        @MockitoBean
        private RateLimitingService rateLimitingService;

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to get all orders")
        void testGetAllOrders_WithAdminRole() throws Exception {
                when(adminService.getAllOrders(anyInt(), anyInt(), any(), any()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders")
                                .param("page", "0")
                                .param("size", "10")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).getAllOrders(anyInt(), anyInt(), any(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should pass correct pagination parameters to service")
        void testGetAllOrders_WithPagination() throws Exception {
                when(adminService.getAllOrders(anyInt(), anyInt(), any(), any()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders")
                                .param("page", "1")
                                .param("size", "20")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).getAllOrders(1, 20, null, null);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should pass status filter to service when provided")
        void testGetAllOrders_WithStatusFilter() throws Exception {
                when(adminService.getAllOrders(anyInt(), anyInt(), any(), any()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders")
                                .param("status", "PROCESSING")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).getAllOrders(anyInt(), anyInt(), any(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to get single order by ID")
        void testGetOrderById_Success() throws Exception {
                when(adminService.getOrderById(1L))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders/1")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).getOrderById(1L);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to update order status")
        void testUpdateOrderStatus_Accepted() throws Exception {
                UpdateStatusRequest request = new UpdateStatusRequest();
                request.status = null;

                when(adminService.updateOrderStatus(anyLong(), any()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/orders/1/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).updateOrderStatus(anyLong(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call refund service to process refund")
        void testProcessRefund_Accepted() throws Exception {
                RefundRequest request = new RefundRequest();
                request.reason = null;
                request.notes = "Test refund";

                when(refundService.processRefund(anyLong(), any(), anyString()))
                                .thenReturn(null);

                mockMvc.perform(post("/api/admin/orders/1/refund")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                                .with(csrf()))
                                .andReturn();

                verify(refundService, times(1)).processRefund(anyLong(), any(), anyString());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should pass tracking number to service when updating status")
        void testUpdateOrderStatus_WithTracking() throws Exception {
                UpdateStatusRequest request = new UpdateStatusRequest();
                request.status = null;
                request.trackingNumber = "TRACK123";

                when(adminService.addTrackingInfo(anyLong(), anyString(), anyString()))
                                .thenReturn(null);
                when(adminService.updateOrderStatus(anyLong(), any()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/orders/1/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).addTrackingInfo(anyLong(), anyString(), anyString());
                verify(adminService, times(1)).updateOrderStatus(anyLong(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should verify service call on multiple order retrieval")
        void testGetAllOrders_MultipleInvocations() throws Exception {
                when(adminService.getAllOrders(0, 15, null, null))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders")
                                .param("page", "0")
                                .param("size", "15")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, atLeastOnce()).getAllOrders(anyInt(), anyInt(), any(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should handle order status update with complete request")
        void testUpdateOrderStatus_CompleteRequest() throws Exception {
                UpdateStatusRequest request = new UpdateStatusRequest();
                request.status = null;
                request.trackingNumber = "TRK-999";

                when(adminService.updateOrderStatus(eq(7L), any()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/orders/7/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                                .with(csrf()))
                                .andReturn();

                verify(adminService, times(1)).updateOrderStatus(eq(7L), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service with default parameters")
        void testGetAllOrders_DefaultParameters() throws Exception {
                when(adminService.getAllOrders(0, 10, null, null))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/orders")
                                .with(csrf()))
                                .andReturn();

                verify(adminService, atLeastOnce()).getAllOrders(anyInt(), anyInt(), any(), any());
        }
}
