package kood.security.auth.controller;

import jakarta.validation.Valid;
import kood.security.auth.dto.UserProfileDTO;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.AuthService;
import kood.eshop.orders.dto.ShippingAddressDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    @Autowired
    private AuthService authService;

    // GET /api/account/me
    @GetMapping("/me")
    public ResponseEntity<UserProfileDTO> getAccount(@AuthenticationPrincipal UserInfo user) {
        if (user == null)
            return ResponseEntity.status(401).build();
        UserProfileDTO dto = authService.buildUserProfileDTO(user);
        return ResponseEntity.ok(dto);
    }

    // PATCH /api/account/me
    @PatchMapping("/me")
    public ResponseEntity<UserProfileDTO> updateAccount(@AuthenticationPrincipal UserInfo user,
            @Valid @RequestBody UserProfileDTO updates) {
        if (user == null)
            return ResponseEntity.status(401).build();
        UserProfileDTO updated = authService.updateUserProfile(user, updates);
        return ResponseEntity.ok(updated);
    }

    // PATCH /api/account/shipping-address
    @PatchMapping("/shipping-address")
    public ResponseEntity<UserProfileDTO> updateShippingAddress(@AuthenticationPrincipal UserInfo user,
            @Valid @RequestBody ShippingAddressDTO address) {
        if (user == null)
            return ResponseEntity.status(401).build();
        UserProfileDTO updated = authService.updateShippingAddress(user, address);
        return ResponseEntity.ok(updated);
    }
}
