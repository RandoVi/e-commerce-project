package kood.eshop.orders.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import kood.eshop.orders.dto.AddressValidationRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Objects;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SuppressWarnings("null")
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("AddressController Tests")
class AddressControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Nested
        @DisplayName("POST /api/address/validate - Valid Addresses")
        class ValidAddressTests {

                @Test
                @DisplayName("Should return 200 OK with valid=true for complete valid address")
                void validateCompleteValidAddress() throws Exception {
                        AddressValidationRequest request = new AddressValidationRequest(
                                        "Pikk",
                                        "1",
                                        "42",
                                        "Tallinn",
                                        "Harjumaa",
                                        "10133",
                                        "EE");

                        mockMvc.perform(post("/api/address/validate")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.valid", Objects.requireNonNull(is(true))))
                                        .andExpect(jsonPath("$.message",
                                                        Objects.requireNonNull(is("Address is valid"))));
                }

                @Test
                @DisplayName("Should validate address without optional building unit")
                void validateAddressWithoutBuildingUnit() throws Exception {
                        AddressValidationRequest request = new AddressValidationRequest(
                                        "Viru",
                                        "64",
                                        null,
                                        "Tallinn",
                                        "Harjumaa",
                                        "10140",
                                        "EE");

                        mockMvc.perform(post("/api/address/validate")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.valid", Objects.requireNonNull(is(true))));
                }
        }

        @Nested
        @DisplayName("POST /api/address/validate - Invalid Addresses")
        class InvalidAddressTests {

                @Test
                @DisplayName("Should return 200 OK with valid=false for invalid postal code")
                void rejectAddressWithInvalidPostalCode() throws Exception {
                        AddressValidationRequest request = new AddressValidationRequest(
                                        "Pikk",
                                        "1",
                                        null,
                                        "Tallinn",
                                        "Harjumaa",
                                        "ABCDE",
                                        "EE");

                        mockMvc.perform(post("/api/address/validate")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.valid", Objects.requireNonNull(is(false))))
                                        .andExpect(jsonPath("$.message")
                                                        .value(Objects.requireNonNull(
                                                                        org.hamcrest.Matchers.containsString(
                                                                                        "Postal code must be 5 digits"))));
                }

                @Test
                @DisplayName("Should return 200 OK with valid=false for invalid country code")
                void rejectAddressWithInvalidCountryCode() throws Exception {
                        AddressValidationRequest request = new AddressValidationRequest(
                                        "Pikk",
                                        "1",
                                        null,
                                        "Tallinn",
                                        "Harjumaa",
                                        "10133",
                                        "Estonia");

                        mockMvc.perform(post("/api/address/validate")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.valid", Objects.requireNonNull(is(false))))
                                        .andExpect(jsonPath("$.message")
                                                        .value(Objects.requireNonNull(
                                                                        org.hamcrest.Matchers.containsString(
                                                                                        "Country must be a 2-letter code"))));
                }

                @Test
                @DisplayName("Should return 200 OK with valid=true for partial address validation")
                void acceptPartialAddressValidation() throws Exception {
                        AddressValidationRequest request = new AddressValidationRequest(
                                        null,
                                        null,
                                        null,
                                        "Tallinn",
                                        null,
                                        "10133",
                                        "EE");

                        mockMvc.perform(post("/api/address/validate")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                        .andExpect(Objects.requireNonNull(status().isOk()))
                                        .andExpect(jsonPath("$.valid", Objects.requireNonNull(is(true))));
                }
        }
}
