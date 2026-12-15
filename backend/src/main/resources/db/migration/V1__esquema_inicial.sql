-- Esquema inicial de la plataforma de transporte intercantonal e interprovincial.
-- Coordenadas en WGS84 (SRID 4326), igual que OpenStreetMap.

CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE cooperativa (
    id           BIGSERIAL PRIMARY KEY,
    nombre       VARCHAR(150) NOT NULL UNIQUE,
    ruc          VARCHAR(13)  UNIQUE,
    telefono     VARCHAR(20),
    email        VARCHAR(120),
    color_hex    VARCHAR(7),
    activa       BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE usuario (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(120) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    nombre          VARCHAR(120) NOT NULL,
    telefono        VARCHAR(20),
    rol             VARCHAR(20)  NOT NULL CHECK (rol IN ('PASAJERO', 'CONDUCTOR', 'ADMIN_COOPERATIVA', 'SUPERADMIN')),
    cooperativa_id  BIGINT REFERENCES cooperativa (id),
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT usuario_staff_con_cooperativa CHECK (
        rol IN ('PASAJERO', 'SUPERADMIN') OR cooperativa_id IS NOT NULL
    )
);

-- Paradas y terminales. Son compartidas entre cooperativas.
CREATE TABLE parada (
    id          BIGSERIAL PRIMARY KEY,
    nombre      VARCHAR(150) NOT NULL,
    ciudad      VARCHAR(100) NOT NULL,
    provincia   VARCHAR(100) NOT NULL,
    tipo        VARCHAR(20)  NOT NULL CHECK (tipo IN ('TERMINAL', 'PARADA')),
    ubicacion   GEOGRAPHY(POINT, 4326) NOT NULL,
    osm_id      BIGINT,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX parada_ubicacion_gix ON parada USING GIST (ubicacion);

CREATE TABLE ruta (
    id              BIGSERIAL PRIMARY KEY,
    cooperativa_id  BIGINT       NOT NULL REFERENCES cooperativa (id),
    codigo          VARCHAR(20)  NOT NULL,
    nombre          VARCHAR(150) NOT NULL,
    -- Trazado sobre la vía (por ejemplo, calculado con OSRM sobre datos de OSM).
    trazado         GEOGRAPHY(LINESTRING, 4326),
    activa          BOOLEAN      NOT NULL DEFAULT TRUE,
    UNIQUE (cooperativa_id, codigo)
);

-- Paradas de una ruta, en orden, con tiempo y tarifa acumulados desde el origen.
CREATE TABLE ruta_parada (
    ruta_id              BIGINT        NOT NULL REFERENCES ruta (id) ON DELETE CASCADE,
    orden                INT           NOT NULL CHECK (orden >= 0),
    parada_id            BIGINT        NOT NULL REFERENCES parada (id),
    minutos_desde_origen INT           NOT NULL CHECK (minutos_desde_origen >= 0),
    tarifa_desde_origen  NUMERIC(6, 2) NOT NULL CHECK (tarifa_desde_origen >= 0),
    PRIMARY KEY (ruta_id, orden),
    UNIQUE (ruta_id, parada_id)
);

CREATE TABLE unidad (
    id              BIGSERIAL PRIMARY KEY,
    cooperativa_id  BIGINT      NOT NULL REFERENCES cooperativa (id),
    numero          INT         NOT NULL,
    placa           VARCHAR(10) NOT NULL UNIQUE,
    capacidad       INT         NOT NULL CHECK (capacidad BETWEEN 1 AND 80),
    estado          VARCHAR(20) NOT NULL DEFAULT 'ACTIVA' CHECK (estado IN ('ACTIVA', 'MANTENIMIENTO', 'INACTIVA')),
    UNIQUE (cooperativa_id, numero)
);

CREATE TABLE viaje (
    id            BIGSERIAL PRIMARY KEY,
    ruta_id       BIGINT      NOT NULL REFERENCES ruta (id),
    unidad_id     BIGINT      NOT NULL REFERENCES unidad (id),
    conductor_id  BIGINT      REFERENCES usuario (id),
    salida        TIMESTAMPTZ NOT NULL,
    estado        VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADO'
                  CHECK (estado IN ('PROGRAMADO', 'EN_CURSO', 'FINALIZADO', 'CANCELADO')),
    retraso_min   INT         NOT NULL DEFAULT 0,
    -- Última posición conocida (el historial va en posicion_viaje).
    ultima_posicion    GEOGRAPHY(POINT, 4326),
    ultima_posicion_en TIMESTAMPTZ
);
CREATE INDEX viaje_salida_idx ON viaje (salida);
CREATE INDEX viaje_ruta_idx ON viaje (ruta_id);

CREATE TABLE posicion_viaje (
    id          BIGSERIAL PRIMARY KEY,
    viaje_id    BIGINT      NOT NULL REFERENCES viaje (id) ON DELETE CASCADE,
    ubicacion   GEOGRAPHY(POINT, 4326) NOT NULL,
    velocidad_kmh REAL,
    registrado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX posicion_viaje_idx ON posicion_viaje (viaje_id, registrado_en DESC);

CREATE TABLE boleto (
    id                BIGSERIAL PRIMARY KEY,
    codigo            UUID          NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    viaje_id          BIGINT        NOT NULL REFERENCES viaje (id),
    pasajero_id       BIGINT        NOT NULL REFERENCES usuario (id),
    asiento           INT           NOT NULL CHECK (asiento >= 1),
    parada_subida_id  BIGINT        NOT NULL REFERENCES parada (id),
    parada_bajada_id  BIGINT        NOT NULL REFERENCES parada (id),
    precio            NUMERIC(6, 2) NOT NULL,
    estado            VARCHAR(20)   NOT NULL DEFAULT 'PAGADO'
                      CHECK (estado IN ('RESERVADO', 'PAGADO', 'USADO', 'CANCELADO')),
    creado_en         TIMESTAMPTZ   NOT NULL DEFAULT now()
);
-- Un asiento no puede venderse dos veces en el mismo viaje (salvo boletos cancelados).
CREATE UNIQUE INDEX boleto_asiento_unico ON boleto (viaje_id, asiento) WHERE estado <> 'CANCELADO';
CREATE INDEX boleto_pasajero_idx ON boleto (pasajero_id);

CREATE TABLE comunicado (
    id              BIGSERIAL PRIMARY KEY,
    cooperativa_id  BIGINT       NOT NULL REFERENCES cooperativa (id),
    ruta_id         BIGINT       REFERENCES ruta (id),
    titulo          VARCHAR(150) NOT NULL,
    contenido       TEXT         NOT NULL,
    publicado_en    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    vigente_hasta   TIMESTAMPTZ
);

-- Incidentes reportados por pasajeros durante un viaje.
CREATE TABLE reporte (
    id           BIGSERIAL PRIMARY KEY,
    viaje_id     BIGINT      NOT NULL REFERENCES viaje (id),
    pasajero_id  BIGINT      NOT NULL REFERENCES usuario (id),
    tipo         VARCHAR(30) NOT NULL CHECK (tipo IN ('RETRASO', 'CONDUCCION_PELIGROSA', 'SOBRECUPO', 'LIMPIEZA', 'OBJETO_PERDIDO', 'OTRO')),
    descripcion  TEXT,
    ubicacion    GEOGRAPHY(POINT, 4326),
    estado       VARCHAR(20) NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'EN_REVISION', 'CERRADO')),
    creado_en    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE calificacion (
    id           BIGSERIAL PRIMARY KEY,
    boleto_id    BIGINT      NOT NULL UNIQUE REFERENCES boleto (id),
    estrellas    SMALLINT    NOT NULL CHECK (estrellas BETWEEN 1 AND 5),
    comentario   TEXT,
    creado_en    TIMESTAMPTZ NOT NULL DEFAULT now()
);
