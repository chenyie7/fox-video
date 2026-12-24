package com.chenyie7.fox.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {
        "com.chenyie7.fox.app",
        "com.chenyie7.fox.framework",
        "com.chenyie7.fox.service"
})
public class FoxAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoxAppApplication.class, args);
    }
}
