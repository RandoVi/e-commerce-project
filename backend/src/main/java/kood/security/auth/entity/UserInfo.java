package kood.security.auth.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Embedded;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import kood.config.EncryptedStringConverter;
import kood.eshop.orders.entity.ShippingAddress;
import kood.security.twoFactorAuth.entity.BackupCode;
import kood.security.util.enums.AuthType;
import kood.security.util.enums.TwoFactorStatus;
import kood.security.util.enums.AdminTier;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_email_hash", columnList = "email_hash", unique = true),
        @Index(name = "idx_oauth_hash", columnList = "oauth_provider_id_hash")
})
public class UserInfo implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @Convert(converter = EncryptedStringConverter.class)
    private String email;

    @Column(name = "email_hash", unique = true, nullable = false)
    private String emailHash;

    @Convert(converter = EncryptedStringConverter.class)
    private String name;

    @Column(nullable = true)
    @Convert(converter = EncryptedStringConverter.class)
    private String firstName;

    @Column(nullable = true)
    @Convert(converter = EncryptedStringConverter.class)
    private String lastName;

    // Can be null for OAuth users
    @Column(nullable = true)
    private String password;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    @JsonIgnore
    private List<String> roles;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthType authType = AuthType.PASSWORD;

    @Column(nullable = true)
    private String oauthProvider;

    @Column(nullable = true)
    @Convert(converter = EncryptedStringConverter.class)
    private String oauthProviderId;

    @Column(name = "oauth_provider_id_hash")
    private String oauthProviderIdHash;

    private String profilePicture;

    @Column(name = "totp_secret")
    @Convert(converter = EncryptedStringConverter.class)
    private String totpSecret;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<BackupCode> backupCodes = new ArrayList<>();

    @Column(name = "two_fa_enabled_at")
    private LocalDateTime twoFaEnabledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "two_factor_status")
    private TwoFactorStatus twoFactorStatus = TwoFactorStatus.DISABLED;

    // Admin tier for role-based access control
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminTier adminTier = AdminTier.USER;

    // Indicates if admin needs to complete initial setup (password + 2FA)
    @Column(nullable = false)
    private boolean requiresAdminSetup = false;

    // Tracking admin promotions
    @Column(name = "promoted_at")
    private LocalDateTime promotedAt;

    @Column(name = "promoted_by_user_id")
    private Long promotedByUserId;

    // Temporary password for initial admin account (gets invalidated after setup)
    @Column(name = "temp_password")
    @Convert(converter = EncryptedStringConverter.class)
    private String tempPassword;

    @Column(name = "temp_password_expires_at")
    private LocalDateTime tempPasswordExpiresAt;

    // Account status fields
    private boolean emailVerified = false;
    private boolean enabled = true;
    private boolean accountNonExpired = true;
    private boolean accountNonLocked = true;
    private boolean credentialsNonExpired = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "firstName", column = @Column(name = "shipping_first_name")),
            @AttributeOverride(name = "lastName", column = @Column(name = "shipping_last_name")),
            @AttributeOverride(name = "addressLine1", column = @Column(name = "shipping_address_line1")),
            @AttributeOverride(name = "addressLine2", column = @Column(name = "shipping_address_line2")),
            @AttributeOverride(name = "city", column = @Column(name = "shipping_city")),
            @AttributeOverride(name = "state", column = @Column(name = "shipping_state")),
            @AttributeOverride(name = "postalCode", column = @Column(name = "shipping_postal_code")),
            @AttributeOverride(name = "country", column = @Column(name = "shipping_country")),
            @AttributeOverride(name = "phone", column = @Column(name = "shipping_phone"))
    })
    private ShippingAddress shippingAddress;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "firstName", column = @Column(name = "billing_first_name")),
            @AttributeOverride(name = "lastName", column = @Column(name = "billing_last_name")),
            @AttributeOverride(name = "addressLine1", column = @Column(name = "billing_address_line1")),
            @AttributeOverride(name = "addressLine2", column = @Column(name = "billing_address_line2")),
            @AttributeOverride(name = "city", column = @Column(name = "billing_city")),
            @AttributeOverride(name = "state", column = @Column(name = "billing_state")),
            @AttributeOverride(name = "postalCode", column = @Column(name = "billing_postal_code")),
            @AttributeOverride(name = "country", column = @Column(name = "billing_country")),
            @AttributeOverride(name = "phone", column = @Column(name = "billing_phone"))
    })
    private ShippingAddress billingAddress;

    public UserInfo() {
    }

    public UserInfo(String email, String password) {
        this.email = email;
        this.password = password;
        this.authType = AuthType.PASSWORD;
    }

    public UserInfo(String email, String password, List<String> roles) {
        this.email = email;
        this.password = password;
        this.roles = roles;
        this.authType = AuthType.PASSWORD;
    }

    @JsonIgnore
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return List.of(new SimpleGrantedAuthority("ROLE_USER"));
        }
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());
    }

    @Override
    public String getUsername() {
        return email; // Use email as username
    }

    @Override
    public boolean isAccountNonExpired() {
        return accountNonExpired;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return credentialsNonExpired;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEmailHash() {
        return emailHash;
    }

    public void setEmailHash(String emailHash) {
        this.emailHash = emailHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFirstName() {
        if (firstName != null && !firstName.trim().isEmpty()) {
            return firstName;
        }
        if (name != null && !name.trim().isEmpty()) {
            return name.split(" ")[0];
        }
        return email.split("@")[0]; // Fallback to email prefix
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        if (lastName != null && !lastName.trim().isEmpty()) {
            return lastName;
        }
        if (name != null && !name.trim().isEmpty()) {
            String[] parts = name.split(" ");
            return parts.length > 1 ? parts[1] : "";
        }
        return "";
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    // Helper method to get full name
    public String getFullName() {
        String first = getFirstName();
        String last = getLastName();
        if (last != null && !last.isEmpty()) {
            return first + " " + last;
        }
        return first;
    }

    // Email verification getter for service compatibility
    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public AuthType getAuthType() {
        return authType;
    }

    public void setAuthType(AuthType authType) {
        this.authType = authType;
    }

    public String getOauthProvider() {
        return oauthProvider;
    }

    public void setOauthProvider(String oauthProvider) {
        this.oauthProvider = oauthProvider;
    }

    public String getOauthProviderId() {
        return oauthProviderId;
    }

    public void setOauthProviderId(String oauthProviderId) {
        this.oauthProviderId = oauthProviderId;
    }

    public String getOauthProviderIdHash() {
        return oauthProviderIdHash;
    }

    public void setOauthProviderIdHash(String oauthProviderIdHash) {
        this.oauthProviderIdHash = oauthProviderIdHash;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
    }

    public TwoFactorStatus getTwoFactorStatus() {
        return twoFactorStatus;
    }

    public void setTwoFactorStatus(TwoFactorStatus status) {
        this.twoFactorStatus = status;
    }

    public String getTotpSecret() {
        return totpSecret;
    }

    public void setTotpSecret(String totpSecret) {
        this.totpSecret = totpSecret;
    }

    public List<BackupCode> getBackupCodes() {
        return backupCodes;
    }

    public void addHashedBackupCode(BackupCode code) {
        backupCodes.add(code);
    }

    public void clearBackupCodes() {
        backupCodes.clear();
    }

    public long getUnusedBackupCodesCount() {
        return backupCodes.stream()
                .filter(code -> !code.isUsed())
                .count();
    }

    public LocalDateTime getTwoFaEnabledAt() {
        return twoFaEnabledAt;
    }

    public void setTwoFaEnabledAt(LocalDateTime twoFaEnabledAt) {
        this.twoFaEnabledAt = twoFaEnabledAt;
    }

    // Admin tier getters and setters
    public AdminTier getAdminTier() {
        return adminTier;
    }

    public void setAdminTier(AdminTier adminTier) {
        this.adminTier = adminTier;
    }

    public boolean isRequiresAdminSetup() {
        return requiresAdminSetup;
    }

    public void setRequiresAdminSetup(boolean requiresAdminSetup) {
        this.requiresAdminSetup = requiresAdminSetup;
    }

    public LocalDateTime getPromotedAt() {
        return promotedAt;
    }

    public void setPromotedAt(LocalDateTime promotedAt) {
        this.promotedAt = promotedAt;
    }

    public Long getPromotedByUserId() {
        return promotedByUserId;
    }

    public void setPromotedByUserId(Long promotedByUserId) {
        this.promotedByUserId = promotedByUserId;
    }

    public String getTempPassword() {
        return tempPassword;
    }

    public void setTempPassword(String tempPassword) {
        this.tempPassword = tempPassword;
    }

    public LocalDateTime getTempPasswordExpiresAt() {
        return tempPasswordExpiresAt;
    }

    public void setTempPasswordExpiresAt(LocalDateTime tempPasswordExpiresAt) {
        this.tempPasswordExpiresAt = tempPasswordExpiresAt;
    }

    public boolean canBeDeleted() {
        return adminTier != AdminTier.SUPER_ADMIN;
    }

    public boolean isAdmin() {
        return adminTier == AdminTier.ADMIN || adminTier == AdminTier.SUPER_ADMIN;
    }

    public boolean isSuperAdmin() {
        return adminTier == AdminTier.SUPER_ADMIN;
    }

    public boolean canPromoteToAdmin() {
        return adminTier == AdminTier.ADMIN || adminTier == AdminTier.SUPER_ADMIN;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setAccountNonExpired(boolean accountNonExpired) {
        this.accountNonExpired = accountNonExpired;
    }

    public void setAccountNonLocked(boolean accountNonLocked) {
        this.accountNonLocked = accountNonLocked;
    }

    public void setCredentialsNonExpired(boolean credentialsNonExpired) {
        this.credentialsNonExpired = credentialsNonExpired;
    }

    @JsonIgnore
    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "UserInfo{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", authType=" + authType +
                ", enabled=" + enabled +
                '}';
    }

    public ShippingAddress getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(ShippingAddress shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public ShippingAddress getBillingAddress() {
        return billingAddress;
    }

    public void setBillingAddress(ShippingAddress billingAddress) {
        this.billingAddress = billingAddress;
    }
}
