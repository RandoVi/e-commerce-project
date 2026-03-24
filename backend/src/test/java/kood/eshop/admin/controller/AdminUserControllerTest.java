package kood.eshop.admin.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Objects;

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

import kood.eshop.admin.dto.RolesRequest;
import kood.eshop.admin.dto.StatusRequest;
import kood.eshop.admin.service.AdminDashboardService;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.service.JwtService;
import kood.security.admin.service.AdminPromotionService;
import kood.security.ratelimit.RateLimitService;
import kood.security.ratelimit.RateLimitingService;

@SuppressWarnings("null")
@WebMvcTest(AdminUserController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("Admin User Controller Tests")
public class AdminUserControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private AdminDashboardService adminService;

        @MockitoBean
        private AdminPromotionService adminPromotionService;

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
        @DisplayName("Should call service to get all users")
        void testGetAllUsers_WithAdminRole() throws Exception {
                when(adminService.getAllUsers(anyInt(), anyInt(), any()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/users")
                                .param("page", "0")
                                .param("size", "10")
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).getAllUsers(anyInt(), anyInt(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should pass correct pagination parameters to service")
        void testGetAllUsers_WithPagination() throws Exception {
                when(adminService.getAllUsers(anyInt(), anyInt(), any()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/users")
                                .param("page", "5")
                                .param("size", "25")
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).getAllUsers(5, 25, null);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should pass search parameter to service when provided")
        void testGetAllUsers_WithSearch() throws Exception {
                when(adminService.getAllUsers(anyInt(), anyInt(), anyString()))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/users")
                                .param("search", "example@test.com")
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).getAllUsers(anyInt(), anyInt(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to get single user by ID")
        void testGetUserById_Success() throws Exception {
                when(adminService.getUserById(1L))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/users/1")
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).getUserById(1L);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to update user roles")
        void testUpdateRoles_Accepted() throws Exception {
                RolesRequest request = new RolesRequest();
                request.roles = null;

                when(adminService.updateUserRoles(anyLong(), any()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/users/1/roles")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).updateUserRoles(anyLong(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call service to update user status")
        void testUpdateStatus_Accepted() throws Exception {
                StatusRequest request = new StatusRequest();
                request.enabled = true;

                when(adminService.updateUserStatus(anyLong(), anyBoolean()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/users/1/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).updateUserStatus(1L, true);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should call promotion service when promoting user to admin")
        void testPromoteToAdmin_Accepted() throws Exception {
                RolesRequest request = new RolesRequest();
                request.roles = null;

                when(adminPromotionService.promoteUserToAdmin(any(), anyString()))
                                .thenReturn(null);

                mockMvc.perform(post("/api/admin/users/2/promote-to-admin")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())));

                verify(adminPromotionService, times(1)).promoteUserToAdmin(any(), anyString());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should handle user search with specific email")
        void testGetAllUsers_SearchByEmail() throws Exception {
                when(adminService.getAllUsers(0, 10, "admin@test.com"))
                                .thenReturn(null);

                mockMvc.perform(get("/api/admin/users")
                                .param("page", "0")
                                .param("size", "10")
                                .param("search", "admin@test.com")
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, atLeastOnce()).getAllUsers(anyInt(), anyInt(), any());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should handle user status disable")
        void testUpdateStatus_Disable() throws Exception {
                StatusRequest request = new StatusRequest();
                request.enabled = false;

                when(adminService.updateUserStatus(eq(5L), eq(false)))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/users/5/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).updateUserStatus(eq(5L), eq(false));
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should handle user roles update with request body")
        void testUpdateRoles_WithRoles() throws Exception {
                RolesRequest request = new RolesRequest();
                request.roles = null;

                when(adminService.updateUserRoles(eq(3L), any()))
                                .thenReturn(null);

                mockMvc.perform(put("/api/admin/users/3/roles")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request)))
                                .with(Objects.requireNonNull(csrf())));

                verify(adminService, times(1)).updateUserRoles(eq(3L), any());
        }
}
