package com.example.demo.repository; // Paquete de los repositorios.

import com.example.demo.model.Pedido; // Entidad que maneja este repositorio.
import org.springframework.data.jpa.repository.JpaRepository; // CRUD automatico.
import org.springframework.data.jpa.repository.Modifying; // Marca una consulta que modifica datos (UPDATE/DELETE).
import org.springframework.data.jpa.repository.Query; // Permite escribir la consulta JPQL a mano.
import org.springframework.data.repository.query.Param; // Une un parametro del metodo con :nombre en la consulta.

import java.util.List; // Lista de resultados.
import java.util.Optional; // Resultado que puede existir o no.

public interface PedidoRepository extends JpaRepository<Pedido, Long> { // Repositorio de pedidos.
    List<Pedido> findAllByOrderByFechaDesc(); // Todos los pedidos, del mas nuevo al mas antiguo.

    List<Pedido> findByUsuarioIdOrderByFechaDesc(Long usuarioId); // Pedidos de un usuario, del mas nuevo al mas antiguo.

    Optional<Pedido> findByCodigo(String codigo); // Busca un pedido por su codigo "HH-12345".

    boolean existsByCodigo(String codigo); // true si el codigo ya esta usado.

    // Al eliminar una cuenta, sus pedidos se conservan como compras sin cuenta asociada.
    @Modifying // Esta consulta cambia datos.
    @Query("update Pedido p set p.usuario = null where p.usuario.id = :usuarioId") // JPQL: quita el usuario de sus pedidos.
    int desvincularUsuario(@Param("usuarioId") Long usuarioId); // Devuelve cuantos pedidos se modificaron.
} // Fin del repositorio.
