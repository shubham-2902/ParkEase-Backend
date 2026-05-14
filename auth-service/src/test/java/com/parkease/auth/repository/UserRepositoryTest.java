package com.parkease.auth.repository;

import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository layer tests using @DataJpaTest.
 *
 * @DataJpaTest:
 *  - Loads only JPA components (no web, no services)
 *  - Uses H2 in-memory database
 *  - Each test runs in a transaction that is rolled back after
 *
 * Covers all custom query methods in UserRepository.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("UserRepository Tests")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User driver;
    private User manager;
    private User admin;
    private User googleUser;

    @BeforeEach
    void setUp() {
        // Clean slate before each test
        userRepository.deleteAll();

        driver = userRepository.save(User.builder()
                .fullName("John Driver")
                .email("driver@test.com")
                .passwordHash("$2a$12$encodedHash")
                .phone("9876543210")
                .role(Role.DRIVER)

                .provider("local")
                .isActive(true)
                .build());

        manager = userRepository.save(User.builder()
                .fullName("Jane Manager")
                .email("manager@test.com")
                .passwordHash("$2a$12$encodedHash")
                .phone("9876543211")
                .role(Role.MANAGER)
                .provider("local")
                .isActive(true)
                .build());

        admin = userRepository.save(User.builder()
                .fullName("Super Admin")
                .email("admin@test.com")
                .passwordHash("$2a$12$encodedHash")
                .role(Role.ADMIN)
                .provider("local")
                .isActive(true)
                .build());

        googleUser = userRepository.save(User.builder()
                .fullName("Google User")
                .email("google@gmail.com")
                .role(Role.DRIVER)
                .provider("google")
                .providerId("google-uid-99999")
                .isActive(true)
                .build());
    }

    // ═══════════════════════════════════════════════════════════════
    // findByEmail Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByEmail()")
    class FindByEmailTests {

        @Test
        @DisplayName("Should find existing user by email")
        void findByEmail_existingEmail_shouldReturnUser() {
            Optional<User> result = userRepository.findByEmail("driver@test.com");

            assertThat(result).isPresent();
            assertThat(result.get().getFullName()).isEqualTo("John Driver");
            assertThat(result.get().getRole()).isEqualTo(Role.DRIVER);
        }

        @Test
        @DisplayName("Should return empty for non-existent email")
        void findByEmail_nonExistentEmail_shouldReturnEmpty() {
            Optional<User> result = userRepository
                .findByEmail("nobody@nowhere.com");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Should be case-sensitive for email lookup")
        void findByEmail_upperCaseEmail_shouldReturnEmpty() {
            // Emails stored in lowercase, uppercase lookup should fail
            Optional<User> result = userRepository
                .findByEmail("DRIVER@TEST.COM");

            assertThat(result).isEmpty();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // existsByEmail Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("existsByEmail()")
    class ExistsByEmailTests {

        @Test
        @DisplayName("Should return true for existing email")
        void existsByEmail_existingEmail_shouldReturnTrue() {
            assertThat(userRepository.existsByEmail("driver@test.com")).isTrue();
        }

        @Test
        @DisplayName("Should return false for non-existent email")
        void existsByEmail_nonExistentEmail_shouldReturnFalse() {
            assertThat(userRepository.existsByEmail("ghost@test.com")).isFalse();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // findAllByRole Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findAllByRole()")
    class FindAllByRoleTests {

        @Test
        @DisplayName("Should return all DRIVER users")
        void findAllByRole_driver_shouldReturnDrivers() {
            List<User> drivers = userRepository.findAllByRole(Role.DRIVER);

            // driver + googleUser both have DRIVER role
            assertThat(drivers).hasSize(2);
            assertThat(drivers)
                .extracting(User::getEmail)
                .containsExactlyInAnyOrder("driver@test.com", "google@gmail.com");
        }

        @Test
        @DisplayName("Should return all MANAGER users")
        void findAllByRole_manager_shouldReturnManagers() {
            List<User> managers = userRepository.findAllByRole(Role.MANAGER);

            assertThat(managers).hasSize(1);
            assertThat(managers.get(0).getEmail()).isEqualTo("manager@test.com");
        }

        @Test
        @DisplayName("Should return all ADMIN users")
        void findAllByRole_admin_shouldReturnAdmins() {
            List<User> admins = userRepository.findAllByRole(Role.ADMIN);

            assertThat(admins).hasSize(1);
            assertThat(admins.get(0).getEmail()).isEqualTo("admin@test.com");
        }

        @Test
        @DisplayName("Should return empty list when no users with role exist")
        void findAllByRole_noUsersWithRole_shouldReturnEmptyList() {
            userRepository.deleteAll();   // Remove all users
            List<User> result = userRepository.findAllByRole(Role.ADMIN);

            assertThat(result).isEmpty();
        }
    }


    // ═══════════════════════════════════════════════════════════════
    // findByPhone Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByPhone()")
    class FindByPhoneTests {

        @Test
        @DisplayName("Should find user by phone number")
        void findByPhone_existingPhone_shouldReturnUser() {
            Optional<User> result = userRepository.findByPhone("9876543210");

            assertThat(result).isPresent();
            assertThat(result.get().getEmail()).isEqualTo("driver@test.com");
        }

        @Test
        @DisplayName("Should return empty for non-existent phone")
        void findByPhone_nonExistentPhone_shouldReturnEmpty() {
            Optional<User> result = userRepository.findByPhone("0000000000");

            assertThat(result).isEmpty();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // findByProviderAndProviderId Tests (OAuth2)
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByProviderAndProviderId() — OAuth2")
    class FindByProviderAndProviderIdTests {

        @Test
        @DisplayName("Should find Google user by provider and providerId")
        void findByProviderAndProviderId_googleUser_shouldReturnUser() {
            Optional<User> result = userRepository
                .findByProviderAndProviderId("google", "google-uid-99999");

            assertThat(result).isPresent();
            assertThat(result.get().getEmail()).isEqualTo("google@gmail.com");
        }

        @Test
        @DisplayName("Should return empty for wrong provider")
        void findByProviderAndProviderId_wrongProvider_shouldReturnEmpty() {
            Optional<User> result = userRepository
                .findByProviderAndProviderId("github", "google-uid-99999");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Should return empty for wrong providerId")
        void findByProviderAndProviderId_wrongProviderId_shouldReturnEmpty() {
            Optional<User> result = userRepository
                .findByProviderAndProviderId("google", "wrong-uid");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Should return empty when local user searched as google")
        void findByProviderAndProviderId_localUserAsGoogle_shouldReturnEmpty() {
            Optional<User> result = userRepository
                .findByProviderAndProviderId("google", "driver@test.com");

            assertThat(result).isEmpty();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Save / Update Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Save and Update")
    class SaveUpdateTests {

        @Test
        @DisplayName("Should persist user with all fields correctly")
        void save_newUser_shouldPersistAllFields() {
            User newUser = User.builder()
                    .fullName("New User")
                    .email("new@test.com")
                    .passwordHash("$2a$12$hash")
                    .role(Role.DRIVER)
                    .provider("local")
                    .isActive(true)
                    .build();

            User saved = userRepository.save(newUser);

            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getFullName()).isEqualTo("New User");
            assertThat(saved.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("Should update user fields on save")
        void save_existingUser_shouldUpdateFields() {
            driver.setFullName("John Updated");
            driver.setPhone("1111111111");
            userRepository.save(driver);

            Optional<User> updated = userRepository.findById(driver.getId());
            assertThat(updated).isPresent();
            assertThat(updated.get().getFullName()).isEqualTo("John Updated");
            assertThat(updated.get().getPhone()).isEqualTo("1111111111");
        }

        @Test
        @DisplayName("Should deactivate user on isActive = false")
        void save_deactivatedUser_shouldPersistInactiveState() {
            driver.setIsActive(false);
            userRepository.save(driver);

            Optional<User> found = userRepository.findById(driver.getId());
            assertThat(found).isPresent();
            assertThat(found.get().getIsActive()).isFalse();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Delete Tests
    // ═══════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Delete")
    class DeleteTests {

        @Test
        @DisplayName("Should delete user by ID")
        void deleteById_existingUser_shouldRemoveFromDB() {
            Long driverId = driver.getId();
            userRepository.deleteById(driverId);

            assertThat(userRepository.findById(driverId)).isEmpty();
        }

        @Test
        @DisplayName("Total count should decrease after delete")
        void deleteById_shouldDecreaseTotalCount() {
            long countBefore = userRepository.count();
            userRepository.deleteById(driver.getId());
            long countAfter = userRepository.count();

            assertThat(countAfter).isEqualTo(countBefore - 1);
        }
    }
}