package com.example.demo.repository; // Paquete de los repositorios (acceso a la base de datos).

import com.example.demo.model.Categoria; // Entidad que maneja este repositorio.
import org.springframework.data.jpa.repository.JpaRepository; // Interfaz base con save, findAll, findById, delete...

import java.util.List; // Lista de resultados.
import java.util.Optional; // Resultado que puede existir o no.

// Spring Data crea la implementacion automaticamente: el SQL se deduce del nombre de cada metodo.
public interface CategoriaRepository extends JpaRepository<Categoria, Long> { // <Entidad, tipo del id>.
    List<Categoria> findAllByOrderByNombreAsc(); // SELECT * FROM categoria ORDER BY nombre ASC.

    Optional<Categoria> findByNombreIgnoreCase(String nombre); // Busca por nombre sin importar mayusculas.

    boolean existsByNombreIgnoreCase(String nombre); // true si ya existe una categoria con ese nombre.
} // Fin del repositorio.
