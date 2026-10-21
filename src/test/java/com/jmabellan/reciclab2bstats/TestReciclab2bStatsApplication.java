package com.jmabellan.reciclab2bstats;

import org.springframework.boot.SpringApplication;

public class TestReciclab2bStatsApplication {

	public static void main(String[] args) {
		SpringApplication.from(Reciclab2bStatsApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
