package com.examease;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ExamEaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExamEaseApplication.class, args);
        System.out.println("""

                ============================================
                 ExamEase backend is running
                 API base: http://localhost:8080/api
                 Health : http://localhost:8080/api/health
                ============================================
                """);
    }
}
