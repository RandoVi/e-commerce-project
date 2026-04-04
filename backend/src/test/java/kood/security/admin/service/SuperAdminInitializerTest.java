package kood.security.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.util.enums.AdminTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SuperAdminInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailHashService emailHashService;

    @TempDir
    Path tempDir;

    private TestableSuperAdminInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new TestableSuperAdminInitializer(userRepository, passwordEncoder, emailHashService);
        ReflectionTestUtils.setField(initializer, "initialAdminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "createDefaultAdmin", true);
        ReflectionTestUtils.setField(initializer, "tempCredentialsFilePath",
                tempDir.resolve("backend/superadmin_temp.txt").toString());
        initializer.setTemporaryPassword("FixedTempPass1!");
    }

    @Test
    void runSkipsCreationWhenCredentialsFileAlreadyExists() throws Exception {
        Path credentialsFile = tempDir.resolve("backend/superadmin_temp.txt");
        Files.createDirectories(credentialsFile.getParent());
        Files.writeString(credentialsFile, "Email: existing@example.com\nTemporary Password: old\n");

        initializer.run();

        verifyNoInteractions(userRepository, passwordEncoder, emailHashService);
        assertTrue(Files.exists(credentialsFile));
        assertEquals("Email: existing@example.com\nTemporary Password: old\n", Files.readString(credentialsFile));
    }

    @Test
    void runCreatesSuperAdminAndCredentialsFileWhenMissing() throws Exception {
        when(userRepository.findAll()).thenReturn(List.of());
        when(userRepository.findByEmailHash("email-hash")).thenReturn(Optional.empty());
        when(emailHashService.generateEmailHash("admin@example.com")).thenReturn("email-hash");
        when(passwordEncoder.encode("FixedTempPass1!")).thenReturn("encoded-temp");
        when(userRepository.save(org.mockito.ArgumentMatchers.any(UserInfo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        initializer.run();

        Path credentialsFile = tempDir.resolve("backend/superadmin_temp.txt");
        assertTrue(Files.exists(credentialsFile));
        String content = Files.readString(credentialsFile);
        assertTrue(content.contains("Email: admin@example.com"));
        assertTrue(content.contains("Temporary Password: FixedTempPass1!"));
        assertTrue(content.contains("Expires At: "));

        verify(emailHashService).generateEmailHash("admin@example.com");
        verify(passwordEncoder).encode("FixedTempPass1!");
        verify(userRepository).save(org.mockito.ArgumentMatchers.any(UserInfo.class));
    }

    @Test
    void ensurePendingCredentialsFileRegeneratesMissingFileForExistingSuperAdmin() throws Exception {
        UserInfo pendingSuperAdmin = new UserInfo();
        pendingSuperAdmin.setEmail("admin@example.com");
        pendingSuperAdmin.setEmailHash("email-hash");
        pendingSuperAdmin.setAdminTier(AdminTier.SUPER_ADMIN);
        pendingSuperAdmin.setRequiresAdminSetup(true);
        pendingSuperAdmin.setRoles(List.of("ADMIN", "USER"));
        pendingSuperAdmin.setTempPassword("old-encoded");
        pendingSuperAdmin.setTempPasswordExpiresAt(LocalDateTime.now().minusHours(1));

        when(userRepository.findAll()).thenReturn(List.of(pendingSuperAdmin));
        when(passwordEncoder.encode("FixedTempPass1!")).thenReturn("encoded-new");
        when(userRepository.save(org.mockito.ArgumentMatchers.any(UserInfo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        boolean created = initializer.ensurePendingSuperAdminCredentialsFile();

        Path credentialsFile = tempDir.resolve("backend/superadmin_temp.txt");
        assertTrue(created);
        assertTrue(Files.exists(credentialsFile));
        String content = Files.readString(credentialsFile);
        assertTrue(content.contains("Email: admin@example.com"));
        assertTrue(content.contains("Temporary Password: FixedTempPass1!"));
        assertEquals("encoded-new", pendingSuperAdmin.getTempPassword());
        assertTrue(pendingSuperAdmin.getTempPasswordExpiresAt().isAfter(LocalDateTime.now()));
        verify(passwordEncoder).encode("FixedTempPass1!");
        verify(userRepository).save(pendingSuperAdmin);
    }

    @Test
    void ensurePendingCredentialsFileReturnsFalseWhenNoPendingSuperAdminExists() {
        when(userRepository.findAll()).thenReturn(List.of());

        boolean created = initializer.ensurePendingSuperAdminCredentialsFile();

        assertFalse(created);
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(UserInfo.class));
    }

    private static final class TestableSuperAdminInitializer extends SuperAdminInitializer {
        private String tempPassword = "FixedTempPass1!";

        private TestableSuperAdminInitializer(UserRepository userRepository,
                PasswordEncoder passwordEncoder,
                EmailHashService emailHashService) {
            super(userRepository, passwordEncoder, emailHashService);
        }

        void setTemporaryPassword(String tempPassword) {
            this.tempPassword = tempPassword;
        }

        @Override
        protected String generateTemporaryPassword() {
            return tempPassword;
        }
    }
}
