package com.ithua;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统 启动类
 *
 * @author wx
 */
@SpringBootApplication
@MapperScan("com.ithua.ai.mapper")
public class Stutest06Application {

    public static void main(String[] args) {
        SpringApplication.run(Stutest06Application.class, args);
    }
}
