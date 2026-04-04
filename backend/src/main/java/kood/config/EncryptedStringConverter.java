package kood.config;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.jasypt.encryption.StringEncryptor;
import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import java.util.concurrent.atomic.AtomicReference;

/**
 * JPA Converter for encrypting/decrypting sensitive string fields
 * Apply to any field with @Convert(converter = EncryptedStringConverter.class)
 * 
 * Automatically handles:
 * - Encryption when persisting data to database
 * - Decryption when reading data from database
 * - Null value handling
 * 
 * Note: This converter uses ApplicationContextProvider to access the
 * StringEncryptor bean
 * because JPA converters are instantiated by Hibernate directly, outside of
 * Spring's
 * dependency injection container. Therefore, @Autowired will not work.
 * 
 * Example usage on entity fields:
 * 
 * @Column(unique = true, nullable = false)
 * @Convert(converter = EncryptedStringConverter.class)
 *                    private String email;
 */
@Converter(autoApply = false)
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    /**
     * Get the StringEncryptor bean from the Spring ApplicationContext.
     * Falls back to creating a local encryptor if context is not ready.
     * 
     * @return the StringEncryptor bean or fallback encryptor
     */
    private StringEncryptor getEncryptor() {
        try {
            StringEncryptor encryptor = ApplicationContextProvider.getBean(StringEncryptor.class);
            if (encryptor != null) {
                return encryptor;
            }
        } catch (Exception e) {
            // Context not ready, fall through to fallback
        }

        // Fallback: create a local encryptor using configured secret
        String secret = System.getenv("ENCRYPTION_SECRET");
        if (secret == null || secret.isBlank()) {
            secret = System.getProperty("encryption.secret");
        }
        if (secret == null || secret.isBlank()) {
            secret = "MyVerySecretEncryptionKey123!";
        }
        return LazyEncryptorHolder.getOrCreate(secret);
    }

    /**
     * Encrypts the attribute value before storing in database
     * 
     * @param attribute The plaintext string to encrypt
     * @return Encrypted value (base64 encoded) or null if input is null
     */
    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return null;
        }
        try {
            return getEncryptor().encrypt(attribute);
        } catch (Exception e) {
            throw new RuntimeException("Error encrypting field: " + e.getMessage(), e);
        }
    }

    /**
     * Decrypts the database value when loading from database
     * 
     * @param dbData The encrypted value (base64 encoded) from database
     * @return Decrypted plaintext string or null if input is null
     */
    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            return getEncryptor().decrypt(dbData);
        } catch (Exception e) {
            // Backward compatibility: older rows may still contain legacy plaintext.
            // Return the stored value so the application can read and gradually re-save it
            // through the encrypted path without breaking existing data.
            return dbData;
        }
    }

    // Holder for a lazily-initialized fallback encryptor keyed by secret
    private static class LazyEncryptorHolder {
        private static final AtomicReference<String> secretRef = new AtomicReference<>();
        private static final AtomicReference<PooledPBEStringEncryptor> instance = new AtomicReference<>();

        static StringEncryptor getOrCreate(String secret) {
            String current = secretRef.get();
            if (current == null || !current.equals(secret)) {
                synchronized (secretRef) {
                    if (secretRef.get() == null || !secretRef.get().equals(secret)) {
                        PooledPBEStringEncryptor enc = new PooledPBEStringEncryptor();
                        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
                        config.setPassword(secret);
                        config.setAlgorithm("PBEWITHHMACSHA512ANDAES_256");
                        config.setKeyObtentionIterations("1000");
                        config.setPoolSize("1");
                        config.setProviderName("SunJCE");
                        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
                        config.setIvGeneratorClassName("org.jasypt.iv.RandomIvGenerator");
                        config.setStringOutputType("base64");
                        enc.setConfig(config);
                        instance.set(enc);
                        secretRef.set(secret);
                    }
                }
            }
            return instance.get();
        }
    }
}
