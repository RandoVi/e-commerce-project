package kood.eshop.orders.controller;

import kood.eshop.orders.dto.AddressValidationRequest;
import kood.eshop.orders.dto.AddressValidationResponse;
import kood.eshop.orders.service.AddressValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Address Controller - handles address validation for Estonian addresses from
 * Maa-amet InAadress widget
 */
@RestController
@RequestMapping("/api/address")
public class AddressController {

    private static final Logger logger = LoggerFactory.getLogger(AddressController.class);
    private final AddressValidationService addressValidationService;

    public AddressController(AddressValidationService addressValidationService) {
        this.addressValidationService = addressValidationService;
    }

    /**
     * POST /api/address/validate
     * 
     * Validates address fields from InAadress widget
     * 
     * @param request Address validation request with fields from InAadress
     * @return Validation response with status and any error messages
     */
    @PostMapping("/validate")
    public ResponseEntity<AddressValidationResponse> validateAddress(@RequestBody AddressValidationRequest request) {
        logger.debug(
                "[ADDRESS VALIDATION] Validating address: street={}, houseNumber={}, municipality={}, postalCode={}, country={}",
                request.street(), request.houseNumber(), request.municipality(), request.postalCode(),
                request.country());

        AddressValidationResponse response = addressValidationService.validateAddress(request);

        if (response.valid()) {
            logger.debug("[ADDRESS VALIDATION] Address validated successfully");
        } else {
            logger.debug("[ADDRESS VALIDATION] Address validation failed: {}", response.message());
        }

        return ResponseEntity.ok(response);
    }
}
