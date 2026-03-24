package kood.security.util.enums;

/**
 * Admin tier levels for the system.
 * SUPER_ADMIN: First admin, cannot be deleted or demoted, has full control
 * ADMIN: Regular admin, can manage other admins but cannot delete super admin
 * USER: Regular user, no admin privileges
 */
public enum AdminTier {
    SUPER_ADMIN("Super Admin"),
    ADMIN("Admin"),
    USER("User");

    private final String displayName;

    AdminTier(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean canPromoteToAdmin() {
        return this == SUPER_ADMIN || this == ADMIN;
    }

    public boolean canDemote(AdminTier targetTier) {
        // Only Super Admin can demote, and they can't demote another Super Admin
        return this == SUPER_ADMIN && targetTier != SUPER_ADMIN;
    }

    public boolean canDelete(AdminTier targetTier) {
        // Only Super Admin can delete, and they can't delete another Super Admin
        return this == SUPER_ADMIN && targetTier != SUPER_ADMIN;
    }
}
