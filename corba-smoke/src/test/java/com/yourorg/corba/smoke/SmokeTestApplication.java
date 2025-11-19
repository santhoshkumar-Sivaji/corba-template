package com.yourorg.corba.smoke;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Test application for smoke tests.
 */
@SpringBootApplication(scanBasePackages = {
    "com.yourorg.corba.adapter",
    "com.yourorg.corba.server",
    "com.yourorg.business"
})
public class SmokeTestApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(SmokeTestApplication.class, args);
    }
}
