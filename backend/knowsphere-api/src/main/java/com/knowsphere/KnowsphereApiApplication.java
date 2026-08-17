package com.knowsphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.knowsphere")
public class KnowsphereApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(KnowsphereApiApplication.class, args);
	}
}
