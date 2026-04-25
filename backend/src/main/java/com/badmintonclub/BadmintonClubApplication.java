package com.badmintonclub;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication(scanBasePackages = "com")
@EntityScan(basePackages = "com")
@EnableScheduling
public class BadmintonClubApplication{
    public static void main(String[] args) {
            SpringApplication.run(BadmintonClubApplication.class, args);
    }
}