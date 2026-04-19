package com.example.taskmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * @SpringBootApplication is a convenience annotation that combines:
 *   - @Configuration    → marks this class as a source of bean definitions
 *   - @EnableAutoConfiguration → tells Spring Boot to auto-configure beans
 *                                based on the dependencies in pom.xml
 *   - @ComponentScan    → scans this package and sub-packages for @Component,
 *                         @Service, @Repository, @Controller, etc.
 */
@SpringBootApplication
public class StudentTaskManagerApplication {

    public static void main(String[] args) {
        // SpringApplication.run() boots the embedded Tomcat server,
        // initializes the Spring context, and starts accepting HTTP requests.
        SpringApplication.run(StudentTaskManagerApplication.class, args);
    }
}
