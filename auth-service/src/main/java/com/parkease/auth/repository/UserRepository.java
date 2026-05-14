package com.parkease.auth.repository;

import com.parkease.auth.entity.User;
import com.parkease.auth.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findAllByRole(Role role);



    Optional<User> findByPhone(String phone);

    // For OAuth2 lookup — find user by provider + providerID
    Optional<User> findByProviderAndProviderId(String provider, String providerId);

    void deleteById(Long id);
}