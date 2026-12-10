-- Datos de prueba SOLO para el perfil dev (db/dev no se incluye en prod ni en tests).
-- Migración repetible: Flyway la vuelve a correr cada vez que cambia este archivo.
-- Las fechas son relativas al momento en que corre. Para "refrescarlas":
--   docker compose down -v && docker compose up -d    (borra la base de dev)

TRUNCATE evento, noticia, lugar, organizador RESTART IDENTITY CASCADE;

-- Medianoche de hoy en hora de Ayacucho
CREATE TEMP TABLE _hoy ON COMMIT DROP AS
SELECT (date_trunc('day', now() AT TIME ZONE 'America/Argentina/Buenos_Aires')
        AT TIME ZONE 'America/Argentina/Buenos_Aires') AS h;

INSERT INTO lugar (nombre, slug, descripcion, direccion, latitud, longitud, imagen_url, instagram) VALUES
    ('Teatro Español', 'teatro-espanol',
     'Sala histórica de la ciudad, con funciones de teatro, música y cine.',
     'Calle Alem 1050, Ayacucho', -37.1512, -58.4871, NULL, 'teatroespanolayacucho'),
    ('Bar La Estación', 'bar-la-estacion',
     'Bar con música en vivo los fines de semana, frente a la vieja estación.',
     'Av. Perón 200, Ayacucho', -37.1468, -58.4842, NULL, 'barlaestacion'),
    ('Centro Cultural Municipal', 'centro-cultural-municipal',
     'Talleres, muestras y actividades para toda la familia.',
     'Calle Moreno 1400, Ayacucho', -37.1530, -58.4895, NULL, 'culturaayacucho'),
    ('Plaza San Martín', 'plaza-san-martin',
     'Plaza principal de la ciudad. Ferias y eventos al aire libre.',
     'Plaza San Martín, Ayacucho', -37.1507, -58.4880, NULL, NULL);

INSERT INTO organizador (nombre, email, telefono, instagram) VALUES
    ('Dirección de Cultura de Ayacucho', 'cultura@example.com', NULL, 'culturaayacucho'),
    ('Club Atlético Ayacucho', 'club@example.com', '2296 000000', 'clubayacucho'),
    ('Feria de Productores Locales', NULL, NULL, 'feriaproductores');

INSERT INTO evento (titulo, slug, descripcion, fecha_inicio, fecha_fin, precio, gratis, link_entradas,
                    estado, destacado, destacado_hasta, origen, contacto_email,
                    lugar_id, categoria_id, organizador_id)
SELECT e.titulo, e.slug, e.descripcion,
       (SELECT h FROM _hoy) + e.inicio,
       (SELECT h FROM _hoy) + e.fin,
       e.precio, e.gratis, e.link, e.estado, e.destacado,
       CASE WHEN e.destacado THEN (SELECT h FROM _hoy) + interval '30 days' END,
       e.origen, e.contacto,
       (SELECT id FROM lugar WHERE slug = e.lugar),
       (SELECT id FROM categoria WHERE slug = e.categoria),
       (SELECT id FROM organizador WHERE nombre = e.organizador)
FROM (VALUES
    ('Peña folklórica de bienvenida', 'pena-folklorica-de-bienvenida',
     'Noche de folklore con músicos de la zona y empanadas caseras.',
     interval '21 hours', interval '1 day 1 hour', 3000.00, FALSE, 'https://example.com/entradas/pena',
     'PUBLICADO', TRUE, 'ADMIN', NULL, 'bar-la-estacion', 'musica', NULL),
    ('Feria de productores locales', 'feria-de-productores-locales',
     'Verduras, quesos, dulces y artesanías de productores de Ayacucho.',
     interval '1 day 9 hours', interval '1 day 13 hours', NULL, TRUE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'plaza-san-martin', 'ferias', 'Feria de Productores Locales'),
    ('"La casa de Bernarda Alba" — elenco local', 'la-casa-de-bernarda-alba-elenco-local',
     'Versión del clásico de García Lorca a cargo del elenco municipal.',
     interval '2 days 21 hours', interval '2 days 22 hours 30 minutes', 5000.00, FALSE, 'https://example.com/entradas/bernarda',
     'PUBLICADO', TRUE, 'ADMIN', NULL, 'teatro-espanol', 'teatro', 'Dirección de Cultura de Ayacucho'),
    ('Taller de títeres para chicos', 'taller-de-titeres-para-chicos',
     'Armamos títeres con materiales reciclados. De 5 a 10 años.',
     interval '3 days 17 hours', interval '3 days 19 hours', NULL, TRUE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'centro-cultural-municipal', 'infantil', 'Dirección de Cultura de Ayacucho'),
    ('Rock en La Estación', 'rock-en-la-estacion',
     'Tres bandas locales en una noche de rock.',
     interval '5 days 22 hours', NULL, 2500.00, FALSE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'bar-la-estacion', 'musica', NULL),
    ('Maratón aniversario 5K y 10K', 'maraton-aniversario-5k-y-10k',
     'Carrera participativa por las calles de la ciudad. Inscripción previa.',
     interval '8 days 8 hours', interval '8 days 12 hours', 8000.00, FALSE, 'https://example.com/inscripcion/maraton',
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'plaza-san-martin', 'deportes', 'Club Atlético Ayacucho'),
    ('Noche de tango', 'noche-de-tango',
     'Clase abierta para principiantes y milonga después.',
     interval '9 days 21 hours', NULL, 1500.00, FALSE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'centro-cultural-municipal', 'musica', NULL),
    ('Festival gastronómico de la tortita negra', 'festival-gastronomico-de-la-tortita-negra',
     'Panaderías de Ayacucho compiten por la mejor tortita negra.',
     interval '12 days 11 hours', interval '12 days 19 hours', NULL, TRUE, NULL,
     'PUBLICADO', TRUE, 'ADMIN', NULL, 'plaza-san-martin', 'gastronomia', 'Dirección de Cultura de Ayacucho'),
    ('Cine infantil en la plaza', 'cine-infantil-en-la-plaza',
     'Proyección al aire libre. Traé tu reposera.',
     interval '15 days 20 hours', NULL, NULL, TRUE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'plaza-san-martin', 'infantil', 'Dirección de Cultura de Ayacucho'),
    ('Stand-up: humor de pueblo', 'stand-up-humor-de-pueblo',
     'Comediantes de la región con sus historias más pueblerinas.',
     interval '19 days 22 hours', NULL, 4000.00, FALSE, 'https://example.com/entradas/standup',
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'teatro-espanol', 'teatro', NULL),
    ('Torneo de fútbol infantil', 'torneo-de-futbol-infantil',
     'Categorías 2014 a 2018. Equipos de toda la zona.',
     interval '22 days 9 hours', interval '22 days 18 hours', NULL, TRUE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, NULL, 'deportes', 'Club Atlético Ayacucho'),
    ('Muestra de fin de año de talleres', 'muestra-de-fin-de-ano-de-talleres',
     'Los talleres municipales muestran lo trabajado en el año.',
     interval '26 days 19 hours', interval '26 days 22 hours', NULL, TRUE, NULL,
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'centro-cultural-municipal', 'teatro', 'Dirección de Cultura de Ayacucho'),
    -- Pendientes de moderación (no aparecen en la API pública)
    ('Clase abierta de zumba', 'clase-abierta-de-zumba',
     'Propuesta enviada desde el formulario.',
     interval '6 days 18 hours', NULL, NULL, TRUE, NULL,
     'PENDIENTE', FALSE, 'FORMULARIO', 'profe.zumba@example.com', 'plaza-san-martin', 'deportes', NULL),
    ('Bingo solidario', 'bingo-solidario',
     'Propuesta enviada desde el formulario.',
     interval '10 days 20 hours', NULL, 1000.00, FALSE, NULL,
     'PENDIENTE', FALSE, 'FORMULARIO', 'bingo@example.com', NULL, 'ferias', NULL)
) AS e(titulo, slug, descripcion, inicio, fin, precio, gratis, link, estado, destacado, origen, contacto,
       lugar, categoria, organizador);

INSERT INTO noticia (titulo, slug, resumen, contenido, imagen_url, publicada_en, estado)
SELECT n.titulo, n.slug, n.resumen, n.contenido, NULL, (SELECT h FROM _hoy) + n.cuando, 'PUBLICADO'
FROM (VALUES
    ('Abrió la inscripción a los talleres culturales de verano', 'abrio-la-inscripcion-a-los-talleres-culturales-de-verano',
     'Teatro, guitarra, pintura y cerámica: hay cupos para chicos y adultos.',
     'La Dirección de Cultura abrió la inscripción a los talleres de verano. Las clases empiezan en enero en el Centro Cultural Municipal.',
     interval '-1 day 10 hours'),
    ('El Teatro Español renueva sus butacas', 'el-teatro-espanol-renueva-sus-butacas',
     'La sala estrenará butacas nuevas para la temporada.',
     'Tras meses de trabajo, el Teatro Español completó el recambio de butacas de la platea.',
     interval '-4 days'),
    ('Se viene la Fiesta de la Tortita Negra', 'se-viene-la-fiesta-de-la-tortita-negra',
     'La plaza se prepara para recibir a panaderías de toda la ciudad.',
     'Este mes se realiza una nueva edición del festival gastronómico en la Plaza San Martín.',
     interval '-7 days')
) AS n(titulo, slug, resumen, contenido, cuando);

-- Ejemplo de evento con hora a confirmar (día completo)
UPDATE evento
SET hora_a_confirmar = TRUE,
    fecha_inicio = (SELECT h FROM _hoy) + interval '22 days',
    fecha_fin    = (SELECT h FROM _hoy) + interval '22 days 23 hours 59 minutes'
WHERE slug = 'torneo-de-futbol-infantil';
