package kood.eshop.payment.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Field;

@SpringBootTest
public class PaymentTransactionEncryptMigrationTest {

        @Autowired
        private JdbcTemplate jdbc;

        @Test
        void migrationEncryptsPlaintextTransactionId() throws Exception {
                // Insert a test row with plaintext transaction_id
                jdbc.update(
                                "INSERT INTO payment_transaction(order_id, transaction_id, amount, currency, status, payment_method, created_at) VALUES (?, ?, ?, ?, ?, ?, current_timestamp)",
                                new Object[] { null, "pi_plain_123", 10.00, "USD", "PROCESSING", "card" });

                // Ensure it exists
                Map<String, Object> row = jdbc.queryForMap(
                                "SELECT id, transaction_id FROM payment_transaction WHERE transaction_id = ?",
                                "pi_plain_123");
                assertNotNull(row);

                // Create migration instance and set secret via reflection
                PaymentTransactionEncryptMigration migration = new PaymentTransactionEncryptMigration(jdbc);
                Field secretField = PaymentTransactionEncryptMigration.class.getDeclaredField("encryptionSecret");
                secretField.setAccessible(true);
                String secret = "test-migration-secret-123";
                secretField.set(migration, secret);

                // Run migration
                migration.run();

                // Read back the updated row
                Map<String, Object> updated = jdbc
                                .queryForMap("SELECT id, transaction_id FROM payment_transaction WHERE id = ?",
                                                row.get("id"));
                String encrypted = (String) updated.get("transaction_id");
                assertNotNull(encrypted);
                assertNotEquals("pi_plain_123", encrypted);

                // Decrypt with matching encryptor to verify original value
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

                String decrypted = enc.decrypt(encrypted);
                assertEquals("pi_plain_123", decrypted);
        }
}
