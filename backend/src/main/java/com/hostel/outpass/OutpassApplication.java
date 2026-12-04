package com.hostel.outpass;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OutpassApplication {
    public static void main(String[] args) {
        SpringApplication.run(OutpassApplication.class, args);
    }
}
