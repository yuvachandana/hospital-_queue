package com.hospital.queue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Hospital Emergency Patient Queue Management System.
 *
 * Run with:  mvn spring-boot:run   and open  http://localhost:8080
 */
@SpringBootApplication
public class HospitalQueueApplication {

    public static void main(String[] args) {
        SpringApplication.run(HospitalQueueApplication.class, args);
    }
}
