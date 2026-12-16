package loan.backend.loan.dto;

import loan.backend.loan.LoanEvent;
import loan.backend.loan.LoanStatus;

import java.time.LocalDateTime;

public record LoanEventResponse(LoanStatus fromStatus, LoanStatus toStatus, String actor, String reason, LocalDateTime at) {
    public static LoanEventResponse from(LoanEvent e) {
        return new LoanEventResponse(e.getFromStatus(), e.getToStatus(), e.getActor(), e.getReason(), e.getAt());
    }
}
