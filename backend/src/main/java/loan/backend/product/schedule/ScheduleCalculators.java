package loan.backend.product.schedule;

import loan.backend.product.InterestMethod;
import org.springframework.stereotype.Component;

/** Picks the calculator for a product's interest method (Strategy pattern). */
@Component
public class ScheduleCalculators {

    private final FlatCalculator flat = new FlatCalculator();
    private final DecliningCalculator declining = new DecliningCalculator();

    public ScheduleCalculator forMethod(InterestMethod method) {
        return switch (method) {
            case FLAT -> flat;
            case DECLINING -> declining;
        };
    }
}
