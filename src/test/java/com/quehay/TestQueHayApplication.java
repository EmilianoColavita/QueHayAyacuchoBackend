package com.quehay;

import org.springframework.boot.SpringApplication;

public class TestQueHayApplication {

	public static void main(String[] args) {
		SpringApplication.from(QueHayApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
