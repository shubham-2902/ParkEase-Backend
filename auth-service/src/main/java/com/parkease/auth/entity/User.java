package com.parkease.auth.entity;

import com.parkease.auth.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * User Entity — mapped to 'users' table in parkease_auth database
 *
 * Supports both:
 *   - Email/password login (passwordHash is set)
 *   - Google OAuth2 login (provider = "google", providerId = Google sub)
 */
@Entity
@Table(name = "users",
    indexes = {
        @Index(name = "idx_email", columnList = "email"),
        @Index(name = "idx_provider", columnList = "provider,providerId")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "passwordHash")   // Never log passwords
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    // Nullable for OAuth2 users (they have no password)
    @Column
    private String passwordHash;

    @Column
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;


    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column
    private String profilePicUrl;

    // ── OAuth2 Fields ──────────────────────────────────────────────
    // "local" for email/password, "google" for Google OAuth2
    @Column
    @Builder.Default
    private String provider = "local";

    // Google's unique user ID ("sub" claim from Google)
    @Column
    private String providerId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}