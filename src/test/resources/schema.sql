DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS marca_eventos;
DROP TABLE IF EXISTS marca_secciones;
DROP TABLE IF EXISTS marcas;
DROP TABLE IF EXISTS empresas;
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
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    usuario_id BIGINT NOT NULL,
    jti VARCHAR(64) NOT NULL,
    familia VARCHAR(36) NOT NULL,
    expira TIMESTAMP NOT NULL,
    revocado BOOLEAN NOT NULL DEFAULT FALSE,
    creado TIMESTAMP NOT NULL,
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
CREATE TABLE empresas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(500),
    sitio_web VARCHAR(300),
    usuario_id BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);
CREATE TABLE marcas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(500),
    logo_url VARCHAR(300),
    empresa_id BIGINT NOT NULL,
    FOREIGN KEY (empresa_id) REFERENCES empresas(id)
);
CREATE TABLE marca_secciones (
    marca_id BIGINT NOT NULL,
    seccion VARCHAR(20) NOT NULL,
    FOREIGN KEY (marca_id) REFERENCES marcas(id)
);
CREATE TABLE marca_eventos (
    marca_id BIGINT NOT NULL,
    evento_id BIGINT NOT NULL,
    FOREIGN KEY (marca_id) REFERENCES marcas(id),
    FOREIGN KEY (evento_id) REFERENCES eventos(id)
);
