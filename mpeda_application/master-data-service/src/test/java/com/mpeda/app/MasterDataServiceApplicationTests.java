//package com.mpeda.app;
//
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//@SpringBootTest
//class MasterDataServiceApplicationTests {
//
//	@Test
//	void contextLoads() {
//	}
//
//}

package com.mpeda.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
// Needs a reachable PostgreSQL: runs only when SPRING_DATASOURCE_URL is set
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = ".+")
class MasterDataServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
