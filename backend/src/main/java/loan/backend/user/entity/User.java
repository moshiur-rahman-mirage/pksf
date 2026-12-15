package loan.backend.user.entity;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import loan.backend.common.entity.BaseEntity;
import loan.backend.user.enums.UserRole;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.PrePersist;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "passwordHash")
@Access(AccessType.FIELD)
public class User extends BaseEntity {

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private UserRole role = UserRole.PKSF_VIEWER;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @PrePersist
    protected void prePersist() {
        if (role == null) {
            role = UserRole.PKSF_VIEWER;
        }
    }
}