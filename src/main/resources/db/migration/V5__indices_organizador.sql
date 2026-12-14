-- Reutilización de organizadores al recibir propuestas: se busca por Instagram y por email
-- (sin distinguir mayúsculas). Índices normales, no únicos: puede haber datos repetidos cargados antes.
CREATE INDEX ix_organizador_instagram ON organizador (lower(instagram));
CREATE INDEX ix_organizador_email ON organizador (lower(email));
