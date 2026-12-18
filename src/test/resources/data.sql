INSERT INTO eventos (slug,nombre,categoria,juego,pais,lugar,fecha_inicio,experiencia,resumen,descripcion) VALUES
('pixel-santiago','Festival Pixel Santiago','Festival','Videojuegos','Chile','Centro Cultural GAM','2025-11-15 10:00:00','Familiar','Encuentro de videojuegos independientes, arcades y comunidad local.','Una jornada para descubrir creadores independientes, jugar clásicos arcade y compartir con comunidades de todo Chile.'),
('arena-cosplay','Arena Cosplay y eSports','Competencia','Valorant','Chile','Movistar Arena, Santiago','2025-11-22 12:00:00','Avanzada','Finales de eSports y pasarela de cosplay en una misma arena.','Vive las finales regionales, conoce a cosplayers invitados y participa en actividades para la comunidad.'),
('retro-valpo','Retro Gaming Valparaiso','Comunidad','Retro','Chile','Parque Cultural de Valparaiso','2025-11-29 11:00:00','Principiante','Consolas clásicas, torneos amistosos e historia gamer.','Una experiencia para jugar en familia, aprender sobre la historia de los videojuegos y participar en torneos amistosos.'),
('pixel-mendoza','Conecta Gamer Mendoza','Festival','League of Legends','Argentina','Espacio Cultural Julio Le Parc','2025-12-06 10:00:00','Intermedia','Torneos, desarrolladores y cultura digital en Mendoza.','Jornada con torneos comunitarios, charlas de desarrollo y encuentros entre jugadores de la región.');

UPDATE eventos SET
    direccion = 'Av. Alameda 227, Santiago',
    organizadores = 'GG Comunidad',
    expositores = 'Pixel Nube, Snack Respawn',
    estacionamiento = TRUE,
    locomocion = TRUE,
    comidas = TRUE,
    alojamiento = FALSE,
    imagen_url = '/media/pixel-santiago.jpg',
    video_url = 'https://www.youtube.com/watch?v=demo'
WHERE slug = 'pixel-santiago';
