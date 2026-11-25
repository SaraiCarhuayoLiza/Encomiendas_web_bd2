-- ============================================================================
-- RutaSur - Datos de prueba (Seed)
-- Nota: los usuarios semilla sin password_hash pueden iniciar sesion con su
-- email + DNI, o puedes registrarte desde la web con tu propia contraseña.
-- ============================================================================

INSERT INTO clientes_publico (id, nombre, ciudad) VALUES
    (1, 'María Fernanda Quispe', 'Ica'),
    (2, 'Carlos Alberto Mendoza', 'Lima'),
    (3, 'Lucía Valeria Paredes', 'Arequipa'),
    (4, 'Jorge Luis Huamán', 'Ica'),
    (5, 'Administrador RutaSur', 'Lima')
ON CONFLICT (id) DO NOTHING;

INSERT INTO clientes_sensible (id, dni, telefono, email, rol) VALUES
    (1, '71234561', '956112233', 'maria.quispe@rutasur.pe', 'CLIENTE'),
    (2, '45678912', '987654321', 'carlos.mendoza@rutasur.pe', 'CLIENTE'),
    (3, '72345678', '954889900', 'lucia.paredes@rutasur.pe', 'CLIENTE'),
    (4, '40112233', '956778899', 'jorge.huaman@rutasur.pe', 'CLIENTE'),
    (5, '99999999', '999000111', 'admin@rutasur.pe', 'ADMIN')
ON CONFLICT (id) DO NOTHING;

SELECT setval(
    pg_get_serial_sequence('clientes_publico', 'id'),
    COALESCE((SELECT MAX(id) FROM clientes_publico), 1),
    true
);

INSERT INTO encomiendas (
    remitente_id, destinatario_nombre, destinatario_dni,
    descripcion_paquete, ciudad_destino, costo_envio, estado, agencia_origen
) VALUES
    (1, 'Pedro Castillo Rojas', '44556677', 'Caja con artesanías de cerámica', 'Lima', 28.50, 'En agencia', 'Ica'),
    (4, 'Ana Sofía Torres', '73344556', 'Documentos contractuales sellados', 'Arequipa', 18.00, 'En tránsito', 'Ica'),
    (2, 'Diego Armando Vega', '48899001', 'Equipo de cómputo embalado', 'Ica', 45.00, 'Entregado', 'Lima'),
    (2, 'Rosa Elena Chávez', '41122334', 'Repuestos automotrices', 'Arequipa', 52.00, 'En tránsito', 'Lima'),
    (3, 'Miguel Ángel Salas', '70011223', 'Textiles de alpaca (2 paquetes)', 'Lima', 39.90, 'En agencia', 'Arequipa');
