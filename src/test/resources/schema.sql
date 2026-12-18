DROP TABLE IF EXISTS eventos;
DROP TABLE IF EXISTS usuario_roles;
DROP TABLE IF EXISTS usuario_juegos;
DROP TABLE IF EXISTS usuarios;
CREATE TABLE usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    avatar_url VARCHAR(300),
    notificaciones_email BOOLEAN NOT NULL,
    notificaciones_push BOOLEAN NOT NULL,
    enabled BOOLEAN NOT NULL
);
CREATE TABLE usuario_roles (
    usuario_id BIGINT NOT NULL,
    rol VARCHAR(20) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);
CREATE TABLE usuario_juegos (
    usuario_id BIGINT NOT NULL,
    juego VARCHAR(80) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);
CREATE TABLE eventos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slug VARCHAR(80) NOT NULL UNIQUE,
    nombre VARCHAR(160) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    juego VARCHAR(100) NOT NULL,
    pais VARCHAR(80) NOT NULL,
    lugar VARCHAR(180) NOT NULL,
    direccion VARCHAR(180),
    fecha_inicio TIMESTAMP NOT NULL,
    experiencia VARCHAR(50) NOT NULL,
    resumen VARCHAR(300) NOT NULL,
    descripcion CLOB NOT NULL,
    organizadores VARCHAR(200),
    expositores VARCHAR(200),
    estacionamiento BOOLEAN NOT NULL DEFAULT FALSE,
    locomocion BOOLEAN NOT NULL DEFAULT FALSE,
    comidas BOOLEAN NOT NULL DEFAULT FALSE,
    alojamiento BOOLEAN NOT NULL DEFAULT FALSE,
    imagen_url VARCHAR(300),
    video_url VARCHAR(300),
    publicado BOOLEAN NOT NULL DEFAULT TRUE,
    creador_id BIGINT,
    FOREIGN KEY (creador_id) REFERENCES usuarios(id)
);
