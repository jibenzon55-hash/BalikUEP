package com.balikuep;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BalikUepApplication {

    public static void main(String[] args) {
        SpringApplication.run(BalikUepApplication.class, args);
    }
}
