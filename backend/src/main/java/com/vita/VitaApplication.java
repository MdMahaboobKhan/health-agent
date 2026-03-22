package com.vita;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * VITA Health Agent — Application Entry Point
 *
 * @SpringBootApplication is a convenience annotation that combines:
 *
 *   @Configuration         — this class can define Spring beans
 *   @EnableAutoConfiguration — Spring Boot auto-configures based on
 *                              dependencies found on the classpath.
 *                              e.g. sees spring-web → sets up Tomcat
 *                              e.g. sees postgresql  → sets up DataSource
 *   @ComponentScan         — scans this package and all sub-packages
 *                            for @Component, @Service, @Controller etc.
 *                            and registers them as beans
 *
 * When you run this, Spring Boot:
 *   1. Scans all classes in com.vita.*
 *   2. Creates and wires all beans
 *   3. Starts embedded Tomcat on port 8080
 *   4. Your API is live
 */
@SpringBootApplication
public class VitaApplication {

    public static void main(String[] args) {
        SpringApplication.run(VitaApplication.class, args);
        System.out.println("""
                
                ██╗   ██╗██╗████████╗ █████╗
                ██║   ██║██║╚══██╔══╝██╔══██╗
                ██║   ██║██║   ██║   ███████║
                ╚██╗ ██╔╝██║   ██║   ██╔══██║
                 ╚████╔╝ ██║   ██║   ██║  ██║
                  ╚═══╝  ╚═╝   ╚═╝   ╚═╝  ╚═╝
                
                Personal Health Agent — Backend Running
                API docs: http://localhost:8080/swagger-ui.html
                Health:   http://localhost:8080/api/v1/health
                """);
    }
}
