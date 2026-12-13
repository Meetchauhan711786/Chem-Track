package com.rpindustries.chemtrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ChemTrackApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChemTrackApplication.class, args);
    }
}
