package com.chenyie7.fox.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {
        "com.chenyie7.fox.admin",
        "com.chenyie7.fox.framework",
        "com.chenyie7.fox.service"
})
public class FoxAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoxAdminApplication.class, args);
    }
}
