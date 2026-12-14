package com.tienda.cannabis.controller;

import com.tienda.cannabis.service.ProductoService;
import java.math.BigDecimal;

import com.tienda.cannabis.dto.*;
import com.tienda.cannabis.model.*;
import com.tienda.cannabis.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.AdditionalAnswers.returnsFirstArg;

/** Prueba el controlador y el servicio de productos sin acceder a la base de datos. */
@ExtendWith(MockitoExtension.class)
class ProductoControllerTest {
    @Mock ProductoRepository productos;
    @Mock CategoriaRepository categorias;
    private ProductoController controlador;
    private final Categoria categoria = new Categoria();
    private final Producto producto = new Producto();
    private final ProductoRequestDto datos = new ProductoRequestDto(7, "  Nuevo ", "indoor",
            "hibrida", BigDecimal.ZERO, BigDecimal.ONE, "Descripción", "Suave",
            null, 1, BigDecimal.TEN, 5, null);

    @BeforeEach
    void configurar() {
        controlador = new ProductoController(new ProductoService(productos, categorias));
        categoria.setNombre("Muestras");
        producto.setId(2);
        producto.setNombre("Original");
        producto.setCategoria(categoria);
        producto.setActivo(true);
    }

    // La lista debe mostrar los productos activos en orden alfabético.
    @Test
    void listarOrdenaActivos() {
        Producto otro = new Producto();
        otro.setNombre("Azul");
        otro.setCategoria(categoria);
        when(productos.findByActivoTrue()).thenReturn(List.of(producto, otro));
        assertEquals(List.of("Azul", "Original"),
                controlador.listar().stream().map(ProductoResumenDto::nombre).toList());
    }

    // El detalle incluye el nombre de la categoría asociada.
    @Test
    void obtenerIncluyeCategoria() {
        when(productos.findByIdAndActivoTrue(2)).thenReturn(Optional.of(producto));
        assertEquals("Muestras", controlador.obtener(2).categoria());
    }

    // Un producto inexistente o inactivo no aparece en la consulta.
    @Test
    void obtenerSinResultadoDevuelve404() {
        var error = assertThrows(ResponseStatusException.class, () -> controlador.obtener(9));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    // El producto nuevo queda activo y conserva los datos enviados.
    @Test
    void crearActivaProducto() {
        when(categorias.findById(7)).thenReturn(Optional.of(categoria));
        when(productos.save(any(Producto.class))).thenAnswer(returnsFirstArg());
        var creado = controlador.crear(datos);
        assertEquals("Nuevo", creado.nombre());
        assertEquals(BigDecimal.TEN, creado.precio());
        assertEquals(5, creado.stock());
        verify(productos).save(argThat(p -> Boolean.TRUE.equals(p.getActivo())));
    }

    // Se evita guardar un producto con un nombre ya registrado.
    @Test
    void crearRechazaDuplicado() {
        when(productos.existsByNombreIgnoreCase("Nuevo")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class, () -> controlador.crear(datos));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(productos, never()).save(any());
    }

    // La creación requiere una categoría existente.
    @Test
    void crearSinCategoriaDevuelve400() {
        var error = assertThrows(ResponseStatusException.class, () -> controlador.crear(datos));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(productos, never()).save(any());
    }

    // Al editar se cambia el nombre y se conserva el identificador.
    @Test
    void actualizarProducto() {
        when(productos.findByIdAndActivoTrue(2)).thenReturn(Optional.of(producto));
        when(categorias.findById(7)).thenReturn(Optional.of(categoria));
        when(productos.save(producto)).thenAnswer(returnsFirstArg());
        var editado = controlador.actualizar(2, datos);
        assertEquals(2, editado.id());
        assertEquals("Nuevo", editado.nombre());
    }

    // La baja guarda el producto como inactivo sin borrar su registro.
    @Test
    void desactivarConservaRegistro() {
        when(productos.findByIdAndActivoTrue(2)).thenReturn(Optional.of(producto));
        controlador.desactivar(2);
        assertFalse(producto.getActivo());
        verify(productos).save(producto);
        verify(productos, never()).delete(any());
    }
}
