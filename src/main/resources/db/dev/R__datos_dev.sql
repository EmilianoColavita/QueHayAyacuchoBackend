-- Datos de prueba SOLO para el perfil dev (db/dev no se incluye en prod ni en tests).
-- Migración repetible: Flyway la vuelve a correr cada vez que cambia este archivo.
-- Las fechas son relativas al momento en que corre. Para "refrescarlas":
--   docker compose down -v && docker compose up -d    (borra la base de dev)

TRUNCATE evento, noticia, lugar, organizador, comercio RESTART IDENTITY CASCADE;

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
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'centro-cultural-municipal', 'otros', 'Dirección de Cultura de Ayacucho'),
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
     'PUBLICADO', FALSE, 'ADMIN', NULL, 'plaza-san-martin', 'otros', 'Dirección de Cultura de Ayacucho'),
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

-- Publicidad: comercios con abono (los precios los crea V7 en todas las envs)
CREATE TEMP TABLE _hoy_dia ON COMMIT DROP AS
SELECT (now() AT TIME ZONE 'America/Argentina/Buenos_Aires')::date AS d;

INSERT INTO comercio (nombre, rubro, texto, destino_tipo, destino_url, espacio, abono_mensual,
                      vigente_desde, vigente_hasta, bonificado, activo, notas)
SELECT c.nombre, c.rubro, c.texto, c.tipo, c.url, c.espacio, c.abono,
       (SELECT d FROM _hoy_dia) + c.desde, (SELECT d FROM _hoy_dia) + c.hasta, c.bonificado, c.activo, c.notas
FROM (VALUES
    ('Panadería La Espiga', 'Panadería', 'Tortitas negras recién hechas todos los días',
     'WHATSAPP', 'https://wa.me/5492296000001', 'DESTACADO_ARRIBA', 45000, -20, 10, FALSE, TRUE, 'Paga por transferencia'),
    ('Pizzería Don Tito', 'Gastronomía', 'Pizza a la piedra para después del show',
     'INSTAGRAM', 'https://www.instagram.com/pizzeriadontito/', 'ENTRE_EVENTOS', 25000, -10, 3, FALSE, TRUE, NULL),
    ('Disquería El Surco', 'Música', 'Vinilos, cuerdas y accesorios',
     'WEB', 'https://example.com/elsurco', 'ENTRE_EVENTOS', 25000, -2, 27, TRUE, TRUE, 'Primer mes bonificado'),
    ('Ferretería Central', 'Ferretería', 'Todo para tu casa, en el centro',
     'WHATSAPP', 'https://wa.me/5492296000004', 'VIDRIERA', 12000, -40, -5, FALSE, TRUE, 'Venció: avisar'),
    ('Heladería Polo Norte', 'Heladería', 'Helado artesanal frente a la plaza',
     'INSTAGRAM', 'https://www.instagram.com/heladeriapolonorte/', 'VIDRIERA', 12000, -15, 15, FALSE, TRUE, NULL)
) AS c(nombre, rubro, texto, tipo, url, espacio, abono, desde, hasta, bonificado, activo, notas);

-- La disquería apunta a Música; el resto son anuncios generales
INSERT INTO comercio_categoria (comercio_id, categoria_id)
SELECT (SELECT id FROM comercio WHERE nombre = 'Disquería El Surco'), (SELECT id FROM categoria WHERE slug = 'musica');

INSERT INTO pago (comercio_id, monto, fecha, periodo_hasta)
SELECT (SELECT id FROM comercio WHERE nombre = p.comercio), p.monto, (SELECT d FROM _hoy_dia) + p.fecha,
       (SELECT d FROM _hoy_dia) + p.hasta
FROM (VALUES
    ('Panadería La Espiga', 45000, -20, 10),
    ('Pizzería Don Tito', 25000, -10, 3),
    ('Ferretería Central', 12000, -40, -5),
    ('Heladería Polo Norte', 12000, -15, 15)
) AS p(comercio, monto, fecha, hasta);

-- Clics de las últimas dos semanas
INSERT INTO clic_diario (comercio_id, fecha, clics)
SELECT c.id, (SELECT d FROM _hoy_dia) - g.n, (c.id * 7 + g.n * 3) % 11
FROM comercio c CROSS JOIN generate_series(0, 13) AS g(n)
WHERE c.vigente_desde <= (SELECT d FROM _hoy_dia) - g.n;
