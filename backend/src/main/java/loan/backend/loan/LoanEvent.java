package loan.backend.loan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One status change of a loan (the timeline). */
@Entity
@Table(name = "loan_event")
@Getter
@Setter
@NoArgsConstructor
public class LoanEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private LoanStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private LoanStatus toStatus;

    @Column(name = "actor", nullable = false, length = 100)
    private String actor;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "at", nullable = false)
    private LocalDateTime at = LocalDateTime.now();
}
