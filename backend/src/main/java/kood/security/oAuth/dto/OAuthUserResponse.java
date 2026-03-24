package kood.security.oAuth.dto;

public class OAuthUserResponse {
    private String email;
    private boolean emailVerified;
    private String fullName;
    private String pictureURL;
    private String provider;
    private String providerId;

    public OAuthUserResponse(String email, boolean emailVerified, String fullName, String pictureURL, String provider,
            String providerId) {
        this.email = email;
        this.emailVerified = emailVerified;
        this.fullName = fullName;
        this.pictureURL = pictureURL;
        this.provider = provider;
        this.providerId = providerId;
    }

    // getters
    public String getEmail() {
        return email;
    }

    public boolean getEmailVerified() {
        return emailVerified;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPictureURL() {
        return pictureURL;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderId() {
        return providerId;
    }
}
