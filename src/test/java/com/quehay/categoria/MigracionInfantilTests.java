package com.quehay.categoria;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.IntegracionTest;

/**
 * V6: los eventos de «Infantil» pasan a «Otros» y la categoría se borra. Se migra un esquema aparte hasta V5,
 * se carga un evento en Infantil y se aplica el resto.
 */
class MigracionInfantilTests extends IntegracionTest {

	private static final String ESQUEMA = "migracion_v6";

	@Autowired
	private DataSource dataSource;

	@AfterEach
	void borrarEsquema() throws SQLException {
		try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
			s.execute("DROP SCHEMA IF EXISTS " + ESQUEMA + " CASCADE");
		}
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void losEventosDeInfantilPasanAOtrosYLaCategoriaSeBorra() throws SQLException {
		flyway("5").migrate();
		ejecutar("""
				INSERT INTO evento (titulo, slug, fecha_inicio, origen, categoria_id)
				VALUES ('Taller de títeres', 'taller-de-titeres', now(), 'ADMIN',
				        (SELECT id FROM categoria WHERE slug = 'infantil')),
				       ('Recital', 'recital', now(), 'ADMIN', (SELECT id FROM categoria WHERE slug = 'musica'))
				""");

		flyway(null).migrate();

		assertThat(consultar("SELECT slug FROM categoria ORDER BY id"))
				.containsExactly("musica", "teatro", "ferias", "deportes", "gastronomia", "otros");
		assertThat(consultar("""
				SELECT e.slug || ':' || c.slug FROM evento e JOIN categoria c ON c.id = e.categoria_id ORDER BY e.id
				""")).containsExactly("taller-de-titeres:otros", "recital:musica");
	}

	private Flyway flyway(String target) {
		var config = Flyway.configure().dataSource(dataSource).schemas(ESQUEMA).createSchemas(true)
				.locations("classpath:db/migration");
		if (target != null) {
			config.target(target);
		}
		return config.load();
	}

	private void ejecutar(String sql) throws SQLException {
		try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
			s.execute("SET search_path TO " + ESQUEMA);
			s.execute(sql);
			s.execute("RESET search_path");
		}
	}

	private List<String> consultar(String sql) throws SQLException {
		try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
			s.execute("SET search_path TO " + ESQUEMA);
			List<String> filas = new ArrayList<>();
			try (ResultSet rs = s.executeQuery(sql)) {
				while (rs.next()) {
					filas.add(rs.getString(1));
				}
			}
			s.execute("RESET search_path");
			return filas;
		}
	}
}
