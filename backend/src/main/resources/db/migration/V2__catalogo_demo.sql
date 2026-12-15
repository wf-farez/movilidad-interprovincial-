-- Datos de ejemplo: corredor Cuenca - Girón - Santa Isabel - Machala (Azuay / El Oro).
-- Las cooperativas son ficticias. Las coordenadas son aproximadas y los trazados
-- unen las paradas en línea recta; se pueden recalcular sobre la vía con OSRM.

INSERT INTO cooperativa (id, nombre, ruc, telefono, email, color_hex) VALUES
    (1, 'Cooperativa Demo Valle de Yunguilla', '0190000000001', '07 000 0001', 'info@yunguilla.demo', '#1B7F5C'),
    (2, 'Transportes Demo Sur Andino',         '0790000000001', '07 000 0002', 'info@surandino.demo', '#C2462E');
SELECT setval('cooperativa_id_seq', 2);

INSERT INTO parada (id, nombre, ciudad, provincia, tipo, ubicacion) VALUES
    (1, 'Terminal Terrestre de Cuenca', 'Cuenca',       'Azuay',  'TERMINAL', ST_GeogFromText('POINT(-78.9932 -2.8918)')),
    (2, 'Feria Libre',                  'Cuenca',       'Azuay',  'PARADA',   ST_GeogFromText('POINT(-79.0225 -2.9035)')),
    (3, 'Tarqui',                       'Cuenca',       'Azuay',  'PARADA',   ST_GeogFromText('POINT(-79.0410 -3.0050)')),
    (4, 'Cumbe',                        'Cuenca',       'Azuay',  'PARADA',   ST_GeogFromText('POINT(-79.0155 -3.0855)')),
    (5, 'Terminal de Girón',            'Girón',        'Azuay',  'TERMINAL', ST_GeogFromText('POINT(-79.1470 -3.1570)')),
    (6, 'Terminal de Santa Isabel',     'Santa Isabel', 'Azuay',  'TERMINAL', ST_GeogFromText('POINT(-79.3130 -3.2735)')),
    (7, 'Pasaje',                       'Pasaje',       'El Oro', 'PARADA',   ST_GeogFromText('POINT(-79.8070 -3.3260)')),
    (8, 'Terminal Terrestre de Machala','Machala',      'El Oro', 'TERMINAL', ST_GeogFromText('POINT(-79.9554 -3.2581)'));
SELECT setval('parada_id_seq', 8);

INSERT INTO ruta (id, cooperativa_id, codigo, nombre, trazado) VALUES
    (1, 1, 'CU-SI', 'Cuenca - Santa Isabel', ST_GeogFromText(
        'LINESTRING(-78.9932 -2.8918, -79.0225 -2.9035, -79.0410 -3.0050, -79.0155 -3.0855, -79.1470 -3.1570, -79.3130 -3.2735)')),
    (2, 1, 'SI-CU', 'Santa Isabel - Cuenca', ST_GeogFromText(
        'LINESTRING(-79.3130 -3.2735, -79.1470 -3.1570, -79.0155 -3.0855, -79.0410 -3.0050, -79.0225 -2.9035, -78.9932 -2.8918)')),
    (3, 2, 'CU-MA', 'Cuenca - Machala', ST_GeogFromText(
        'LINESTRING(-78.9932 -2.8918, -79.1470 -3.1570, -79.3130 -3.2735, -79.8070 -3.3260, -79.9554 -3.2581)')),
    (4, 2, 'MA-CU', 'Machala - Cuenca', ST_GeogFromText(
        'LINESTRING(-79.9554 -3.2581, -79.8070 -3.3260, -79.3130 -3.2735, -79.1470 -3.1570, -78.9932 -2.8918)'));
SELECT setval('ruta_id_seq', 4);

INSERT INTO ruta_parada (ruta_id, orden, parada_id, minutos_desde_origen, tarifa_desde_origen) VALUES
    (1, 0, 1,   0, 0.00), (1, 1, 2,  15, 0.50), (1, 2, 3,  30, 0.75), (1, 3, 4,  45, 1.00),
    (1, 4, 5,  65, 1.50), (1, 5, 6,  95, 2.50),
    (2, 0, 6,   0, 0.00), (2, 1, 5,  30, 1.00), (2, 2, 4,  50, 1.50), (2, 3, 3,  65, 1.75),
    (2, 4, 2,  80, 2.25), (2, 5, 1,  95, 2.50),
    (3, 0, 1,   0, 0.00), (3, 1, 5,  60, 1.50), (3, 2, 6,  90, 2.50), (3, 3, 7, 180, 5.50),
    (3, 4, 8, 210, 6.50),
    (4, 0, 8,   0, 0.00), (4, 1, 7,  30, 1.00), (4, 2, 6, 120, 4.00), (4, 3, 5, 150, 5.00),
    (4, 4, 1, 210, 6.50);

INSERT INTO unidad (id, cooperativa_id, numero, placa, capacidad) VALUES
    (1, 1, 11, 'ABC-1011', 40),
    (2, 1, 12, 'ABC-1012', 40),
    (3, 1, 15, 'ABC-1015', 30),
    (4, 2, 21, 'ODA-2021', 44),
    (5, 2, 22, 'ODA-2022', 44);
SELECT setval('unidad_id_seq', 5);

INSERT INTO comunicado (cooperativa_id, ruta_id, titulo, contenido, vigente_hasta) VALUES
    (1, NULL, 'Bienvenidos a la versión demo',
     'Estos datos son de ejemplo. Las cooperativas y los horarios no son reales.', NULL);
