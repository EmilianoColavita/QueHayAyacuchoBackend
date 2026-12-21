-- Tarjeta #21/#26: «Infantil» deja de ser una categoría. Decisión del dueño: se crea «Otros» para lo
-- que no entra en las demás, los eventos de Infantil pasan a Otros y después se borra Infantil.
-- Ícono «sparkles» (lucide): es el genérico que el frontend ya usa para íconos que no conoce.
INSERT INTO categoria (nombre, slug, icono)
SELECT 'Otros', 'otros', 'sparkles'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE slug = 'otros');

UPDATE evento
SET categoria_id   = (SELECT id FROM categoria WHERE slug = 'otros'),
    actualizado_en = now()
WHERE categoria_id = (SELECT id FROM categoria WHERE slug = 'infantil');

DELETE FROM categoria WHERE slug = 'infantil';
