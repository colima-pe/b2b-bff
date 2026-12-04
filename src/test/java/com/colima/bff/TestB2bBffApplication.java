package com.colima.bff;

import org.springframework.boot.SpringApplication;

public class TestB2bBffApplication {

    public static void main(String[] args) {
        SpringApplication.from(B2bBffApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
