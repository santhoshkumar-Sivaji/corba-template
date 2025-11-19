package com.r3.corba.smoke;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Test application for smoke tests.
 */
@SpringBootApplication(scanBasePackages = {
    "com.r3.corba.adapter",
    "com.r3.corba.server",
    "com.r3.business"
})
public class SmokeTestApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(SmokeTestApplication.class, args);
    }
}
