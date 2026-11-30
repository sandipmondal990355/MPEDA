package com.mpeda.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class ReportingAuditServiceApplication {
	static {
		// Enforce standard UTC timezone globally to prevent PostgreSQL startup packet error:
		// "FATAL: invalid value for parameter "TimeZone": "Asia/Calcutta"" on Windows systems
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	}

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(ReportingAuditServiceApplication.class, args);
	}

}
