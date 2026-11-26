package com.example.demo.repository;

import com.example.demo.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaIgnoreCase(String categoria);

    long countByCategoriaIgnoreCase(String categoria);

    List<Producto> findByStockLessThanEqualOrderByStockAsc(Integer stock);

    // Bloquea la fila mientras se descuenta el stock, asi dos compras simultaneas no venden la misma unidad.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> findByIdParaActualizar(@Param("id") Long id);

    @Modifying
    @Query("update Producto p set p.categoria = :nuevo where lower(p.categoria) = lower(:anterior)")
    int renombrarCategoria(@Param("anterior") String anterior, @Param("nuevo") String nuevo);
}
