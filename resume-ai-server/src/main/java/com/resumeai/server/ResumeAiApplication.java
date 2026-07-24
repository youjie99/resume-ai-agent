package com.resumeai.server;

import org.springframework.boot.SpringApplication;

import org.springframework.boot.autoconfigure.SpringBootApplication;



@SpringBootApplication(
        scanBasePackages = "com.resumeai"
)
public class ResumeAiApplication {


    public static void main(String[] args){

        SpringApplication.run(
                ResumeAiApplication.class,args
        );

    }

}