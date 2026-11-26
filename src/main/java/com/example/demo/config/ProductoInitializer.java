package com.example.demo.config;

import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.service.CatalogoService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Carga el catalogo inicial de HuertoHogar la primera vez que arranca (si no hay productos)
// y registra como categoria cada categoria usada por los productos.
@Component
@Order(1)
public class ProductoInitializer implements CommandLineRunner {

    private final ProductoRepository productoRepository;
    private final CatalogoService catalogoService;

    public ProductoInitializer(ProductoRepository productoRepository, CatalogoService catalogoService) {
        this.productoRepository = productoRepository;
        this.catalogoService = catalogoService;
    }

    @Override
    public void run(String... args) {
        if (productoRepository.count() == 0) cargarCatalogo();
        productoRepository.findAll().stream()
                .map(Producto::getCategoria)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .forEach(catalogoService::asegurarCategoria);
    }

    private void cargarCatalogo() {

        guardar("Manzanas Fuji", "Frutas Frescas", 1200, 10, 32, "kg", "Valle del Maule", "img/manzanas-fuji.png",
                "Manzanas crocantes y jugosas, recién cosechadas. Ideales para colaciones sanas.",
                "Cultivo local con manejo responsable del suelo y cosecha de temporada.",
                "Huella de carbono baja gracias a su producción y distribución local.");
        guardar("Naranjas Valencia", "Frutas Frescas", 1000, 0, 26, "kg", "Valle de Azapa", "img/naranjas.jpg",
                "Naranjas dulces con alto contenido de jugo y vitamina C natural.",
                "Producción de temporada con selección manual de cada fruto.",
                "Producto de temporada que reduce el uso de almacenamiento prolongado.");
        guardar("Plátanos Cavendish", "Frutas Frescas", 800, 15, 40, "kg", "Importación Directa", "img/platanos.jpg",
                "Plátanos de textura suave y maduración perfecta para batidos y repostería.",
                "Seleccionados por madurez para evitar desperdicios en el hogar.",
                "Distribución planificada para conservar la frescura y reducir mermas.");
        guardar("Zanahorias Orgánicas", "Verduras Orgánicas", 900, 10, 20, "kg", "Región de O'Higgins", "img/zanahorias.png",
                "Cultivadas sin pesticidas en suelos ricos en nutrientes. Sabor intenso y textura firme.",
                "Manejo orgánico y cuidado del suelo durante todo el cultivo.",
                "Cultivo cercano que favorece recorridos de entrega más cortos.");
        guardar("Espinacas Frescas", "Verduras Orgánicas", 700, 10, 15, "bolsa 500 g", "Melipilla", "img/espinaca.png",
                "Hojas verdes lavadas, listas para ensaladas o salteados llenos de hierro.",
                "Cosecha cuidadosa y empaque práctico para conservar sus hojas.",
                "Se entrega fresca para reducir el desperdicio por pérdida de calidad.");
        guardar("Pimientos Tricolores", "Verduras Orgánicas", 1500, 0, 28, "kg", "Limache", "img/pimentones.jpg",
                "Surtido de pimientos rojo, verde y amarillo de cultivo bajo invernadero.",
                "Cultivo protegido con uso eficiente del agua y cosecha manual.",
                "Producción local que disminuye la distancia entre huerto y hogar.");
        guardar("Miel Orgánica", "Productos Orgánicos", 5000, 0, 12, "frasco 500 g", "Apicultores locales", "img/miel-organica.png",
                "Miel multifloral 100% pura y no procesada de apicultores locales.",
                "Apicultura responsable que protege las colmenas y la biodiversidad.",
                "Apoya la polinización y el trabajo de productores de la zona.");
        guardar("Quinua Orgánica", "Productos Orgánicos", 3200, 0, 18, "kg", "Altiplano Chileno", "img/quinoa.jpg",
                "Superalimento andino rico en proteínas, fibra y libre de gluten.",
                "Cultivo tradicional con selección y limpieza cuidadosa del grano.",
                "Producto seco de larga duración que ayuda a evitar desperdicios.");
        guardar("Leche Entera", "Productos Lácteos", 1800, 0, 22, "botella 1 L", "Granjas de Osorno", "img/leche.jpg",
                "Leche de libre pastoreo, pasteurizada y fresca del día.",
                "Producida por granjas familiares con cuidado del ganado y envases retornables.",
                "Envase retornable y abastecimiento directo desde granjas locales.");
    }

    private void guardar(String nombre, String categoria, double precio, int descuento, int stock, String unidad,
                         String origen, String imagenUrl, String descripcion, String practicas, String impacto) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setCategoria(categoria);
        p.setPrecio(precio);
        p.setDescuento(descuento);
        p.setStock(stock);
        p.setUnidad(unidad);
        p.setOrigen(origen);
        p.setImagenUrl(imagenUrl);
        p.setDescripcion(descripcion);
        p.setPracticas(practicas);
        p.setImpacto(impacto);
        productoRepository.save(p);
    }
}
