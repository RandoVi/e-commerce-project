package kood.eshop.payment.migration;

import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * One-off migration utility to encrypt existing plaintext `transaction_id`
 * values in `payment_transaction` table. Runs only when
 * `app.migrations.encryptPaymentTransactions=true` is set.
 */
@Component
@ConditionalOnProperty(name = "app.migrations.encryptPaymentTransactions", havingValue = "true")
public class PaymentTransactionEncryptMigration implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    @Value("${encryption.secret:}")
    private String encryptionSecret;

    public PaymentTransactionEncryptMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) throws Exception {
        if (encryptionSecret == null || encryptionSecret.isBlank()) {
            encryptionSecret = System.getenv("ENCRYPTION_SECRET");
        }
        if (encryptionSecret == null || encryptionSecret.isBlank()) {
            throw new RuntimeException("ENCRYPTION_SECRET not provided; aborting migration");
        }

        PooledPBEStringEncryptor enc = new PooledPBEStringEncryptor();
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(encryptionSecret);
        config.setAlgorithm("PBEWITHHMACSHA512ANDAES_256");
        config.setKeyObtentionIterations("1000");
        config.setPoolSize("1");
        config.setProviderName("SunJCE");
        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
        config.setIvGeneratorClassName("org.jasypt.iv.RandomIvGenerator");
        config.setStringOutputType("base64");
        enc.setConfig(config);

        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, transaction_id FROM payment_transaction");
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("id")).longValue();
            Object txObj = row.get("transaction_id");
            if (txObj == null)
                continue;
            String tx = txObj.toString();
            // Heuristic: Stripe PaymentIntent IDs usually start with "pi_".
            if (tx.startsWith("pi_")) {
                String encrypted = enc.encrypt(tx);
                jdbc.update("UPDATE payment_transaction SET transaction_id = ? WHERE id = ?", encrypted, id);
            }
        }
    }
}
