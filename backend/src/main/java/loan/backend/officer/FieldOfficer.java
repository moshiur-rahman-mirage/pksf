package loan.backend.officer;

import jakarta.persistence.*;
import loan.backend.branch.Branch;
import loan.backend.common.entity.BaseEntity;
import loan.backend.user.entity.User;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

@Entity
@Table(name = "field_officer")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"user", "branch"})
public class FieldOfficer extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "employee_code", nullable = false, length = 20) private String employeeCode;
    @Column(name = "full_name", nullable = false, length = 100)    private String fullName;
    @Column(name = "phone", length = 20)                           private String phone;
    @Column(name = "joined_on")                                    private LocalDate joinedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OfficerStatus status = OfficerStatus.ACTIVE;
}
