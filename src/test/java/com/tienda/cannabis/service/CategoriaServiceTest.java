package com.tienda.cannabis.service;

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

/** Comprueba las reglas de las categorías con repositorios simulados. */
@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {
    @Mock CategoriaRepository categorias;
    @Mock ProductoRepository productos;
    private CategoriaService servicio;
    private final Categoria categoria = new Categoria();
    private final CategoriaRequestDto datos = new CategoriaRequestDto("  Abonos ", "Naturales");

    @BeforeEach
    void configurar() {
        servicio = new CategoriaService(categorias, productos);
        categoria.setId(7);
        categoria.setNombre("Macetas");
    }

    // Comprueba el orden por nombre y el total de productos de cada categoría.
    @Test
    void listarOrdenaYCuentaProductos() {
        Categoria otra = new Categoria();
        otra.setId(8);
        otra.setNombre("Abonos");
        when(categorias.findAll()).thenReturn(List.of(categoria, otra));
        when(productos.countByCategoriaId(7)).thenReturn(3L);
        when(productos.countByCategoriaId(8)).thenReturn(0L);

        assertEquals(List.of(new CategoriaDto(8, "Abonos", null, 0),
                new CategoriaDto(7, "Macetas", null, 3)), servicio.listar());
    }

    // Una consulta sin resultados debe informar que la categoría no existe.
    @Test
    void obtenerInexistenteDevuelve404() {
        var error = assertThrows(ResponseStatusException.class, () -> servicio.obtener(99));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    // Al crear se quitan los espacios y se devuelve el identificador asignado.
    @Test
    void crearLimpiaNombre() {
        when(categorias.save(any(Categoria.class))).thenAnswer(invocacion -> {
            Categoria nueva = invocacion.getArgument(0);
            nueva.setId(9);
            return nueva;
        });
        assertEquals(new CategoriaDto(9, "Abonos", "Naturales", 0), servicio.crear(datos));
    }

    // Un nombre repetido debe impedir el guardado.
    @Test
    void crearRechazaDuplicados() {
        when(categorias.existsByNombreIgnoreCase("Abonos")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class, () -> servicio.crear(datos));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(categorias, never()).save(any());
    }

    // La edición conserva el identificador de la categoría original.
    @Test
    void actualizarConservaId() {
        when(categorias.findById(7)).thenReturn(Optional.of(categoria));
        when(categorias.save(categoria)).thenAnswer(returnsFirstArg());
        assertEquals(new CategoriaDto(7, "Abonos", "Naturales", 0), servicio.actualizar(7, datos));
    }

    // Si hay productos asociados, se protege la categoría.
    @Test
    void eliminarConProductosDevuelve409() {
        when(categorias.findById(7)).thenReturn(Optional.of(categoria));
        when(productos.countByCategoriaId(7)).thenReturn(1L);
        var error = assertThrows(ResponseStatusException.class, () -> servicio.eliminar(7));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(categorias, never()).delete(any());
    }

    // Una categoría sin productos se puede eliminar.
    @Test
    void eliminarCategoriaVacia() {
        when(categorias.findById(7)).thenReturn(Optional.of(categoria));
        servicio.eliminar(7);
        verify(categorias).delete(categoria);
    }
}
