package com.HospitalManagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootTest
class HospitalManagementApplicationTests {

	@Test
	void contextLoads() {
		BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
		System.out.println("HASHED_PASSWORD_START:" + encoder.encode("Ram@1234") + ":HASHED_PASSWORD_END");
	}

}

