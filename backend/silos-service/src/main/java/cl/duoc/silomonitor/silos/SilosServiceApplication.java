package cl.duoc.silomonitor.silos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada del microservicio de silos. */
@SpringBootApplication
public class SilosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SilosServiceApplication.class, args);
    }
}
