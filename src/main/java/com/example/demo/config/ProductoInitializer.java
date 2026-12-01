package com.example.demo.config; // Paquete de configuracion y datos iniciales.

import com.example.demo.model.Producto; // Entidad producto.
import com.example.demo.repository.ProductoRepository; // Acceso a la tabla producto.
import com.example.demo.service.CatalogoService; // Servicio del catalogo (para crear categorias).
import org.springframework.boot.CommandLineRunner; // Su run() se ejecuta al arrancar.
import org.springframework.core.annotation.Order; // Orden de ejecucion.
import org.springframework.stereotype.Component; // Componente de Spring.

// Carga el catalogo inicial de HuertoHogar la primera vez que arranca (si no hay productos)
// y registra como categoria cada categoria usada por los productos.
@Component // Spring la detecta y la ejecuta al arrancar.
@Order(1) // Se ejecuta primero (antes que DataInitializer).
public class ProductoInitializer implements CommandLineRunner { // Inicio de la clase.

    private final ProductoRepository productoRepository; // Repositorio de productos.
    private final CatalogoService catalogoService; // Servicio para asegurar las categorias.

    public ProductoInitializer(ProductoRepository productoRepository, CatalogoService catalogoService) { // Spring inyecta las dependencias.
        this.productoRepository = productoRepository; // Guarda el repositorio.
        this.catalogoService = catalogoService; // Guarda el servicio.
    } // Fin del constructor.

    @Override // Implementa CommandLineRunner.
    public void run(String... args) { // Se ejecuta una vez al arrancar.
        if (productoRepository.count() == 0) cargarCatalogo(); // Solo carga productos si la tabla esta vacia.
        productoRepository.findAll().stream() // Recorre todos los productos...
                .map(Producto::getCategoria) // ...toma el nombre de su categoria...
                .filter(c -> c != null && !c.isBlank()) // ...descarta las vacias...
                .distinct() // ...quita las repetidas...
                .forEach(catalogoService::asegurarCategoria); // ...y crea en la tabla categoria las que falten.
    } // Fin de run.

    private void cargarCatalogo() { // Inserta los 9 productos de ejemplo.

        guardar("Manzanas Fuji", "Frutas Frescas", 1200, 10, 32, "kg", "Valle del Maule", "img/manzanas-fuji.png", // Producto 1: nombre, categoria, precio, descuento, stock, unidad, origen, imagen...
                "Manzanas crocantes y jugosas, recién cosechadas. Ideales para colaciones sanas.", // ...descripcion...
                "Cultivo local con manejo responsable del suelo y cosecha de temporada.", // ...practicas...
                "Huella de carbono baja gracias a su producción y distribución local."); // ...impacto.
        guardar("Naranjas Valencia", "Frutas Frescas", 1000, 0, 26, "kg", "Valle de Azapa", "img/naranjas.jpg", // Producto 2.
                "Naranjas dulces con alto contenido de jugo y vitamina C natural.", // Descripcion.
                "Producción de temporada con selección manual de cada fruto.", // Practicas.
                "Producto de temporada que reduce el uso de almacenamiento prolongado."); // Impacto.
        guardar("Plátanos Cavendish", "Frutas Frescas", 800, 15, 40, "kg", "Importación Directa", "img/platanos.jpg", // Producto 3.
                "Plátanos de textura suave y maduración perfecta para batidos y repostería.", // Descripcion.
                "Seleccionados por madurez para evitar desperdicios en el hogar.", // Practicas.
                "Distribución planificada para conservar la frescura y reducir mermas."); // Impacto.
        guardar("Zanahorias Orgánicas", "Verduras Orgánicas", 900, 10, 20, "kg", "Región de O'Higgins", "img/zanahorias.png", // Producto 4.
                "Cultivadas sin pesticidas en suelos ricos en nutrientes. Sabor intenso y textura firme.", // Descripcion.
                "Manejo orgánico y cuidado del suelo durante todo el cultivo.", // Practicas.
                "Cultivo cercano que favorece recorridos de entrega más cortos."); // Impacto.
        guardar("Espinacas Frescas", "Verduras Orgánicas", 700, 10, 15, "bolsa 500 g", "Melipilla", "img/espinaca.png", // Producto 5.
                "Hojas verdes lavadas, listas para ensaladas o salteados llenos de hierro.", // Descripcion.
                "Cosecha cuidadosa y empaque práctico para conservar sus hojas.", // Practicas.
                "Se entrega fresca para reducir el desperdicio por pérdida de calidad."); // Impacto.
        guardar("Pimientos Tricolores", "Verduras Orgánicas", 1500, 0, 28, "kg", "Limache", "img/pimentones.jpg", // Producto 6.
                "Surtido de pimientos rojo, verde y amarillo de cultivo bajo invernadero.", // Descripcion.
                "Cultivo protegido con uso eficiente del agua y cosecha manual.", // Practicas.
                "Producción local que disminuye la distancia entre huerto y hogar."); // Impacto.
        guardar("Miel Orgánica", "Productos Orgánicos", 5000, 0, 12, "frasco 500 g", "Apicultores locales", "img/miel-organica.png", // Producto 7.
                "Miel multifloral 100% pura y no procesada de apicultores locales.", // Descripcion.
                "Apicultura responsable que protege las colmenas y la biodiversidad.", // Practicas.
                "Apoya la polinización y el trabajo de productores de la zona."); // Impacto.
        guardar("Quinua Orgánica", "Productos Orgánicos", 3200, 0, 18, "kg", "Altiplano Chileno", "img/quinoa.jpg", // Producto 8.
                "Superalimento andino rico en proteínas, fibra y libre de gluten.", // Descripcion.
                "Cultivo tradicional con selección y limpieza cuidadosa del grano.", // Practicas.
                "Producto seco de larga duración que ayuda a evitar desperdicios."); // Impacto.
        guardar("Leche Entera", "Productos Lácteos", 1800, 0, 22, "botella 1 L", "Granjas de Osorno", "img/leche.jpg", // Producto 9.
                "Leche de libre pastoreo, pasteurizada y fresca del día.", // Descripcion.
                "Producida por granjas familiares con cuidado del ganado y envases retornables.", // Practicas.
                "Envase retornable y abastecimiento directo desde granjas locales."); // Impacto.
    } // Fin de cargarCatalogo.

    private void guardar(String nombre, String categoria, double precio, int descuento, int stock, String unidad, // Crea y guarda un producto...
                         String origen, String imagenUrl, String descripcion, String practicas, String impacto) { // ...con todos sus datos.
        Producto p = new Producto(); // Nuevo producto vacio.
        p.setNombre(nombre); // Nombre.
        p.setCategoria(categoria); // Categoria.
        p.setPrecio(precio); // Precio normal.
        p.setDescuento(descuento); // Porcentaje de descuento.
        p.setStock(stock); // Unidades disponibles.
        p.setUnidad(unidad); // Unidad de venta.
        p.setOrigen(origen); // Procedencia.
        p.setImagenUrl(imagenUrl); // Ruta de la imagen.
        p.setDescripcion(descripcion); // Descripcion.
        p.setPracticas(practicas); // Practicas de cultivo.
        p.setImpacto(impacto); // Impacto ambiental.
        productoRepository.save(p); // INSERT en la tabla producto.
    } // Fin de guardar.
} // Fin de la clase.
