package com.toxiccomment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ToxicCommentApplication {
    public static void main(String[] args) {
        SpringApplication.run(ToxicCommentApplication.class, args);
    }
}
