package com.example.demo.repository; // Paquete de los repositorios.

import com.example.demo.model.Producto; // Entidad que maneja este repositorio.
import jakarta.persistence.LockModeType; // Tipos de bloqueo de filas.
import org.springframework.data.jpa.repository.JpaRepository; // CRUD automatico.
import org.springframework.data.jpa.repository.Lock; // Aplica un bloqueo a la consulta.
import org.springframework.data.jpa.repository.Modifying; // Consulta que modifica datos.
import org.springframework.data.jpa.repository.Query; // Consulta JPQL escrita a mano.
import org.springframework.data.repository.query.Param; // Nombre de los parametros de la consulta.

import java.util.List; // Lista de resultados.
import java.util.Optional; // Resultado que puede existir o no.

public interface ProductoRepository extends JpaRepository<Producto, Long> { // Repositorio de productos.
    List<Producto> findByCategoriaIgnoreCase(String categoria); // Productos de una categoria (sin importar mayusculas).

    long countByCategoriaIgnoreCase(String categoria); // Cuantos productos tiene una categoria.

    List<Producto> findByStockLessThanEqualOrderByStockAsc(Integer stock); // Productos con stock <= valor, del menor al mayor.

    // Bloquea la fila mientras se descuenta el stock, asi dos compras simultaneas no venden la misma unidad.
    @Lock(LockModeType.PESSIMISTIC_WRITE) // SELECT ... FOR UPDATE: otra transaccion espera hasta que esta termine.
    @Query("select p from Producto p where p.id = :id") // Busca el producto por id.
    Optional<Producto> findByIdParaActualizar(@Param("id") Long id); // Se usa al crear un pedido.

    @Modifying // Esta consulta cambia datos.
    @Query("update Producto p set p.categoria = :nuevo where lower(p.categoria) = lower(:anterior)") // Cambia la categoria de todos sus productos.
    int renombrarCategoria(@Param("anterior") String anterior, @Param("nuevo") String nuevo); // Devuelve cuantos productos cambiaron.
} // Fin del repositorio.
