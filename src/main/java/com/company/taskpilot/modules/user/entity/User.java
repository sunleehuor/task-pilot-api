package com.company.taskpilot.modules.user.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "users",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_users_phone_code_phone_number",
            columnNames = {"phone_code", "phone_number"}))
@Getter
@Setter
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Generated
  @Column(name = "uuid", nullable = false, unique = true, updatable = false, insertable = false)
  private UUID uuid;

  @Column(name = "phone_number", nullable = false, length = 12)
  private String phoneNumber;

  @Column(name = "phone_code", nullable = false, length = 3)
  private String phoneCode = "855";

  @Column(name = "name", length = 50)
  private String name;

  @Column(nullable = false)
  private String password;

  @Column(name = "dob")
  private LocalDate dob;

  @Column(nullable = false)
  private boolean enabled = true;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
