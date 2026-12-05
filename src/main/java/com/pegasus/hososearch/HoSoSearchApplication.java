package com.pegasus.hososearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HoSoSearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(HoSoSearchApplication.class, args);
    }
}
