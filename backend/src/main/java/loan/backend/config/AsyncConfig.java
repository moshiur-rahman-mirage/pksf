package loan.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Lets @Async methods (the audit listener) run on a background thread. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
