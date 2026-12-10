-- Ajustes pedidos por el frontend.

-- Evento con fecha conocida pero hora a confirmar: se guarda el día completo
-- (fecha_inicio 00:00, fecha_fin 23:59) y el front muestra solo la fecha.
ALTER TABLE evento ADD COLUMN hora_a_confirmar BOOLEAN NOT NULL DEFAULT FALSE;

-- Eventos de más de 24 h (ferias de varios días, festivales). Los filtros por día
-- los incluyen en todos los días que abarcan; los más cortos cuentan solo por el día
-- de inicio (una peña de 21:00 a 01:00 es "del jueves", no "del viernes").
ALTER TABLE evento ADD COLUMN multi_dia BOOLEAN
    GENERATED ALWAYS AS (fecha_fin IS NOT NULL AND fecha_fin - fecha_inicio > INTERVAL '24 hours') STORED;

-- Fecha de última modificación para el sitemap.
ALTER TABLE lugar   ADD COLUMN actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE noticia ADD COLUMN actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now();
