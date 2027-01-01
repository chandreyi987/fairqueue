package com.fairqueue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FairQueueApplication {
    public static void main(String[] args) {
        SpringApplication.run(FairQueueApplication.class, args);
    }
}
