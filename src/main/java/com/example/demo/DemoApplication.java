package com.example.demo; // Paquete raiz: Spring busca componentes (@Service, @RestController...) desde aqui hacia abajo.

import org.springframework.boot.SpringApplication; // Clase que arranca la aplicacion Spring Boot.
import org.springframework.boot.autoconfigure.SpringBootApplication; // Anotacion que activa la configuracion automatica.

// Punto de entrada del backend: al ejecutar "mvn spring-boot:run" se ejecuta el main de esta clase.
@SpringBootApplication // = @Configuration + @EnableAutoConfiguration + @ComponentScan (busca todas las clases del proyecto).
public class DemoApplication { // Clase principal de la aplicacion.
    public static void main(String[] args) { // Metodo que Java ejecuta primero.
        SpringApplication.run(DemoApplication.class, args); // Levanta Spring, el servidor Tomcat en el puerto 8080 y la conexion a MySQL.
    } // Fin del main.
} // Fin de la clase.
