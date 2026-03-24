package kood.security.reCaptcha.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.reCaptcha.dto.RecaptchaRequest;
import kood.security.reCaptcha.service.RecaptchaService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@DisplayName("ReCaptchaController Tests")
class ReCaptchaControllerTests {

        // Not testing services, because this too is mostly external API

        @Mock
        private RecaptchaService recaptchaService;

        @InjectMocks
        private ReCaptchaController reCaptchaController;

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(reCaptchaController).build();
                objectMapper = new ObjectMapper();
        }

        @Nested
        @DisplayName("reCAPTCHA Tests")
        class RecaptchaTests {

                @Test
                @DisplayName("Should verify reCAPTCHA v3 successfully")
                void verifyRecaptcha_V3_Success() throws Exception {
                        ReCaptchaResponse recaptchaResult = new ReCaptchaResponse(true, 0.9, "register", null,
                                        "localhost", null);

                        RecaptchaRequest requestBody = new RecaptchaRequest("testToken", "v3", "Test token for score");

                        when(recaptchaService.verify(any(String.class), any(String.class)))
                                        .thenReturn(recaptchaResult);

                        mockMvc.perform(post("/api/recaptcha")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(requestBody))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.success").value(true))
                                        .andExpect(jsonPath("$.score").value(0.9));
                }

                @Test
                @DisplayName("Should require v2 when v3 score is low")
                void verifyRecaptcha_V3_LowScore() throws Exception {
                        ReCaptchaResponse recaptchaResult = new ReCaptchaResponse(false, 0.0, "register", null,
                                        "localhost", java.util.List.of("low-score"));

                        RecaptchaRequest requestBody = new RecaptchaRequest("testToken", "v3", "Test token for score");

                        when(recaptchaService.verify(anyString(), anyString()))
                                        .thenReturn(recaptchaResult);

                        mockMvc.perform(post("/api/recaptcha")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(requestBody))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.success").value(false))
                                        .andExpect(jsonPath("$.requireV2").value(true));
                }
        }
}
