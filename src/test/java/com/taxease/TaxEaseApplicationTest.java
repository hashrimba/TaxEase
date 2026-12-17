package com.taxease;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class TaxEaseApplicationTest {

    @Test
    void contextLoads() {
        // Flyway and Hibernate must agree on the schema at startup.
    }
}
