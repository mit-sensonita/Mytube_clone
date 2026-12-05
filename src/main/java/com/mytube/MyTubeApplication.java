package com.mytube;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MyTubeApplication {
    public static void main(String[] args) {
        SpringApplication.run(MyTubeApplication.class, args);
    }
}
