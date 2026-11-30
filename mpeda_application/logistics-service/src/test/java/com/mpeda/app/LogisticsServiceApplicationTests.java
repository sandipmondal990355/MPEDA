package com.mpeda.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

/** Full-context smoke test; needs a reachable PostgreSQL, so it only runs when DB_URL is set. */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class LogisticsServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
