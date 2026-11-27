package com.xiaoya.accounting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 小芽记账服务启动类。
 */
@EnableScheduling
@SpringBootApplication
public class AccountingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                AccountingServiceApplication.class,
                args
        );
    }
}