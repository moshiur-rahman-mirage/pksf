package loan.backend.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import loan.backend.common.entity.BaseEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "po")
@Getter
@Setter
@NoArgsConstructor
public class PO extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "registration_no", unique = true, length = 50)
    private String registrationNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private POType type = POType.NGO;

    @Column(name = "division", length = 50)
    private String division;

    @Column(name = "district", nullable = false, length = 50)
    private String district;

    @Column(name = "upazila", length = 50)
    private String upazila;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "contact_name", length = 100)
    private String contactName;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "website", length = 100)
    private String website;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private POStatus status = POStatus.ACTIVE;

    @Column(name = "joined_on")
    private LocalDate joinedOn;

    @Column(name = "credit_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal creditLimit = BigDecimal.ZERO;
}
