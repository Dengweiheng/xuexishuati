package com.example.studyquiz;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.example.studyquiz.mapper")
public class StudyQuizApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudyQuizApplication.class, args);
    }
}
