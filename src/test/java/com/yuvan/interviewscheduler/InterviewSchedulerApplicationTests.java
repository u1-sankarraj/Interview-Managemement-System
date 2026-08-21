package com.yuvan.interviewscheduler;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * The cheapest, highest-value test in the suite: if any bean is missing, any @Autowired
 * dependency can't be satisfied, or any configuration class is broken, this fails fast
 * instead of surfacing as a confusing runtime error in a later test or in production.
 */
@SpringBootTest
@ActiveProfiles("test")
class InterviewSchedulerApplicationTests {

    @Test
    void contextLoads() {
        // Intentionally empty - success is the entire Spring context starting without error.
    }
}
