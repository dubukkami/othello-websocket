package com.othello;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OthelloWebSocketApplication {
    public static void main(String[] args) {
        SpringApplication.run(OthelloWebSocketApplication.class, args);
    }
}