-- Los lugares se eligen desde Google Maps (Places Autocomplete en el frontend).
-- google_place_id identifica el lugar en Google: si dos propuestas eligen el mismo
-- lugar, se reutiliza el registro existente en vez de duplicarlo.
ALTER TABLE lugar
    ADD COLUMN google_place_id VARCHAR(255),
    ADD COLUMN google_maps_url VARCHAR(500),
    ADD CONSTRAINT uk_lugar_google_place_id UNIQUE (google_place_id);
