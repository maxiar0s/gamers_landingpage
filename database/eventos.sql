-- MySQL 8.0+ | Datos de demostración para la agenda gamer.
CREATE DATABASE IF NOT EXISTS comunidad_gamer CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE comunidad_gamer;

CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    avatar_url VARCHAR(300),
    notificaciones_email BOOLEAN NOT NULL,
    notificaciones_push BOOLEAN NOT NULL,
    enabled BOOLEAN NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS usuario_roles (
    usuario_id BIGINT NOT NULL,
    rol VARCHAR(20) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS usuario_juegos (
    usuario_id BIGINT NOT NULL,
    juego VARCHAR(80) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    usuario_id BIGINT NOT NULL,
    jti VARCHAR(64) NOT NULL,
    familia VARCHAR(36) NOT NULL,
    expira DATETIME NOT NULL,
    revocado BOOLEAN NOT NULL DEFAULT FALSE,
    creado DATETIME NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    KEY idx_refresh_tokens_familia (familia)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS eventos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    slug VARCHAR(80) NOT NULL UNIQUE,
    nombre VARCHAR(160) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    juego VARCHAR(100) NOT NULL,
    pais VARCHAR(80) NOT NULL,
    lugar VARCHAR(180) NOT NULL,
    fecha_inicio DATETIME NOT NULL,
    experiencia VARCHAR(50) NOT NULL,
    resumen VARCHAR(300) NOT NULL,
    descripcion TEXT NOT NULL,
    direccion VARCHAR(180),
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
    FOREIGN KEY (creador_id) REFERENCES usuarios(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS empresas (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(500),
    sitio_web VARCHAR(300),
    usuario_id BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS marcas (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(500),
    logo_url VARCHAR(300),
    empresa_id BIGINT NOT NULL,
    FOREIGN KEY (empresa_id) REFERENCES empresas(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS marca_secciones (
    marca_id BIGINT NOT NULL,
    seccion VARCHAR(20) NOT NULL,
    FOREIGN KEY (marca_id) REFERENCES marcas(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS marca_eventos (
    marca_id BIGINT NOT NULL,
    evento_id BIGINT NOT NULL,
    FOREIGN KEY (marca_id) REFERENCES marcas(id) ON DELETE CASCADE,
    FOREIGN KEY (evento_id) REFERENCES eventos(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO eventos (slug,nombre,categoria,juego,pais,lugar,fecha_inicio,experiencia,resumen,descripcion) VALUES
('pixel-santiago','Festival Pixel Santiago','Festival','Videojuegos','Chile','Centro Cultural GAM','2025-11-15 10:00:00','Familiar','Encuentro de videojuegos independientes, arcades y comunidad local.','Una jornada para descubrir creadores independientes, jugar clásicos arcade y compartir con comunidades de todo Chile.'),
('arena-cosplay','Arena Cosplay y eSports','Competencia','Valorant','Chile','Movistar Arena, Santiago','2025-11-22 12:00:00','Avanzada','Finales de eSports y pasarela de cosplay en una misma arena.','Vive las finales regionales, conoce a cosplayers invitados y participa en actividades para la comunidad.'),
('retro-valpo','Retro Gaming Valparaiso','Comunidad','Retro','Chile','Parque Cultural de Valparaiso','2025-11-29 11:00:00','Principiante','Consolas clásicas, torneos amistosos e historia gamer.','Una experiencia para jugar en familia, aprender sobre la historia de los videojuegos y participar en torneos amistosos.'),
('pixel-mendoza','Conecta Gamer Mendoza','Festival','League of Legends','Argentina','Espacio Cultural Julio Le Parc','2025-12-06 10:00:00','Intermedia','Torneos, desarrolladores y cultura digital en Mendoza.','Jornada con torneos comunitarios, charlas de desarrollo y encuentros entre jugadores de la región.')
ON DUPLICATE KEY UPDATE nombre=VALUES(nombre), categoria=VALUES(categoria), juego=VALUES(juego), pais=VALUES(pais), lugar=VALUES(lugar), fecha_inicio=VALUES(fecha_inicio), experiencia=VALUES(experiencia), resumen=VALUES(resumen), descripcion=VALUES(descripcion);
