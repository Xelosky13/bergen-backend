package com.bergenperfumes.bergen_backend.service;

import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import com.bergenperfumes.bergen_backend.dto.pedido.CrearPedidoDTO;
import org.junit.jupiter.api.BeforeEach;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;

// Pruebas de integración del módulo de pedidos con PostgreSQL local.
@EnabledIfSystemProperty(named = "pedidos.integration", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:5433/bergen_pedidos_test",
        "spring.datasource.username=bergen_test",
        "spring.datasource.password=${BERGEN_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class PedidoServiceIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PedidoService pedidoService;
    private Long idUsuario;
    private Long idProducto;
    private Long idCarrito;
    private Long idMetodoPago;
    private Long idMetodoEnvio;
    // Verificar que las pruebas utilicen exclusivamente PostgreSQL local
    @Test
    void verificarConexionBaseDatosLocal() {

        String baseDatos = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        String usuario = jdbcTemplate.queryForObject(
                "SELECT current_user",
                String.class
        );

        assertEquals("bergen_pedidos_test", baseDatos);
        assertEquals("bergen_test", usuario);
    }

    // Preparar los datos ficticios necesarios para las pruebas de integración
    @BeforeEach
    void prepararDatos() {

        assertEquals(
                "bergen_pedidos_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        assertEquals(
                "bergen_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_user",
                        String.class
                )
        );

        // Limpiar los datos ficticios de las pruebas anteriores
        jdbcTemplate.execute("""
                TRUNCATE TABLE
                    detalle_pedido,
                    pedido,
                    carrito_item,
                    carrito,
                    producto,
                    usuario,
                    categoria,
                    marca,
                    rol,
                    estado,
                    metodo_pago,
                    metodo_envio
                RESTART IDENTITY CASCADE
                """);

        // Registrar el rol y el usuario de prueba
        Long idRol = jdbcTemplate.queryForObject(
                "INSERT INTO rol (nombre) VALUES (?) RETURNING id_rol",
                Long.class, "CLIENTE"
        );

        idUsuario = jdbcTemplate.queryForObject(
                """
                INSERT INTO usuario
                (id_rol, rut, nombre, apellidos, correo, contrasena_hash, fecha_registro, activo)
                VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, true)
                RETURNING id_usuario
                """,
                Long.class, idRol, "12345678-5", "Cliente", "Prueba",
                "cliente@prueba.cl", "hash_ficticio"
        );

        // Registrar la categoría y la marca
        Long idCategoria = jdbcTemplate.queryForObject(
                "INSERT INTO categoria (nombre, activa) VALUES (?, true) RETURNING id_categoria",
                Long.class, "Perfumes de prueba"
        );

        Long idMarca = jdbcTemplate.queryForObject(
                "INSERT INTO marca (nombre, activa) VALUES (?, true) RETURNING id_marca",
                Long.class, "Marca de prueba"
        );

        // Registrar el producto con cinco unidades de stock
        idProducto = jdbcTemplate.queryForObject(
                """
                INSERT INTO producto
                (id_categoria, id_marca, nombre, precio, stock, destacado, activo, fecha_creacion)
                VALUES (?, ?, ?, ?, ?, false, true, CURRENT_TIMESTAMP)
                RETURNING id_producto
                """,
                Long.class, idCategoria, idMarca, "Perfume de prueba",
                new BigDecimal("49990"), 5
        );

        // Registrar el carrito del cliente
        idCarrito = jdbcTemplate.queryForObject(
                """
                INSERT INTO carrito (id_usuario, fecha_actualizacion)
                VALUES (?, CURRENT_TIMESTAMP)
                RETURNING id_carrito
                """,
                Long.class, idUsuario
        );

        // Agregar dos unidades del producto al carrito
        jdbcTemplate.update(
                """
                INSERT INTO carrito_item (id_carrito, id_producto, cantidad)
                VALUES (?, ?, ?)
                """,
                idCarrito, idProducto, 2
        );

        // Registrar el estado inicial del pedido
        jdbcTemplate.update(
                "INSERT INTO estado (nombre) VALUES (?)",
                "PENDIENTE_PAGO"
        );

        // Registrar el método de pago
        idMetodoPago = jdbcTemplate.queryForObject(
                """
                INSERT INTO metodo_pago (nombre, activo)
                VALUES (?, true)
                RETURNING id_metodo_pago
                """,
                Long.class, "Transferencia"
        );

        // Registrar el método de envío
        idMetodoEnvio = jdbcTemplate.queryForObject(
                """
                INSERT INTO metodo_envio (nombre, costo, activo)
                VALUES (?, ?, true)
                RETURNING id_metodo_envio
                """,
                Long.class, "Retiro en tienda", BigDecimal.ZERO
        );

    }

    // Provocar un fallo al eliminar los productos del carrito
    private void provocarFalloAlVaciarCarrito() {

        jdbcTemplate.execute("""
                CREATE OR REPLACE FUNCTION provocar_fallo_carrito()
                RETURNS TRIGGER AS $$
                BEGIN
                    RAISE EXCEPTION 'Fallo intencional al vaciar el carrito';
                END;
                $$ LANGUAGE plpgsql
                """);

        jdbcTemplate.execute("""
                CREATE TRIGGER trigger_fallo_carrito
                BEFORE DELETE ON carrito_item
                FOR EACH ROW
                EXECUTE FUNCTION provocar_fallo_carrito()
                """);
    }

    // Eliminar el trigger y la función utilizados para provocar el fallo
    @AfterEach
    void limpiarTrigger() {

        assertEquals("bergen_pedidos_test", jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        ));

        assertEquals("bergen_test", jdbcTemplate.queryForObject(
                "SELECT current_user",
                String.class
        ));

        jdbcTemplate.execute("""
                DROP TRIGGER IF EXISTS trigger_fallo_carrito
                ON carrito_item
                """);

        jdbcTemplate.execute("""
                DROP FUNCTION IF EXISTS provocar_fallo_carrito()
                """);
    }
    
    // Verificar que un fallo al vaciar el carrito revierta toda la transacción
    @Test
    void crearPedidoConFalloRevierteTransaccion() {

        CrearPedidoDTO dto = new CrearPedidoDTO();
        dto.setIdMetodoPago(idMetodoPago);
        dto.setIdMetodoEnvio(idMetodoEnvio);

        provocarFalloAlVaciarCarrito();

        // Ejecutar la creación del pedido y comprobar el fallo intencional
        RuntimeException excepcion = assertThrows(
                RuntimeException.class,
                () -> pedidoService.crearPedido(idUsuario, dto)
        );

        Throwable causa = excepcion;

        while (causa.getCause() != null) {
            causa = causa.getCause();
        }

        assertTrue(causa.getMessage().contains(
                "Fallo intencional al vaciar el carrito"
        ));

        // Verificar que no se haya registrado el pedido
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedido",
                Long.class
        ));

        // Verificar que no se hayan registrado los detalles
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM detalle_pedido",
                Long.class
        ));

        // Verificar que el producto conserve su stock original
        assertEquals(5, jdbcTemplate.queryForObject(
                "SELECT stock FROM producto WHERE id_producto = ?",
                Integer.class, idProducto
        ));

        // Verificar que el carrito conserve sus productos
        assertEquals(2, jdbcTemplate.queryForObject(
                """
                SELECT cantidad FROM carrito_item
                WHERE id_carrito = ? AND id_producto = ?
                """,
                Integer.class, idCarrito, idProducto
        ));
    }

    // Verificar que una compra exitosa persista todos los cambios
    @Test
    void crearPedidoExitosoPersisteCambios() {

        CrearPedidoDTO dto = new CrearPedidoDTO();
        dto.setIdMetodoPago(idMetodoPago);
        dto.setIdMetodoEnvio(idMetodoEnvio);

        // Crear el pedido utilizando el servicio real
        var pedido = pedidoService.crearPedido(idUsuario, dto);

        assertNotNull(pedido.getIdPedido());
        assertEquals("PENDIENTE_PAGO", pedido.getEstado());
        assertEquals(new BigDecimal("99980.00"), pedido.getTotal().setScale(2));

        // Verificar que el pedido se haya registrado
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedido",
                Long.class
        ));

        // Verificar que se hayan registrado los detalles
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM detalle_pedido",
                Long.class
        ));

        // Verificar que se haya descontado el stock
        assertEquals(3, jdbcTemplate.queryForObject(
                "SELECT stock FROM producto WHERE id_producto = ?",
                Integer.class, idProducto
        ));

        // Verificar que el carrito haya quedado vacío
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM carrito_item WHERE id_carrito = ?",
                Long.class, idCarrito
        ));
    }
}