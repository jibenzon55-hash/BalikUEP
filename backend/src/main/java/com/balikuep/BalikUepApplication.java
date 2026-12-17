package com.balikuep;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync // AI matching runs in the background, see MatchRunner
public class BalikUepApplication {

    public static void main(String[] args) {
        SpringApplication.run(BalikUepApplication.class, args);
    }
}
