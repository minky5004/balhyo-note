package io.github.minky5004.notebalhyo.notebook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class DueDateMigrationTest {

	@TempDir
	Path dataDir;

	@Test
	void 꺼낼_날이_없던_노트는_손댄_날에서_3일_뒤가_된다() {
		var dataSource = new DriverManagerDataSource("jdbc:h2:file:" + dataDir.resolve("note-balhyo"), "sa", "");
		var flyway = Flyway.configure().dataSource(dataSource);
		flyway.target("1").load().migrate();
		var jdbc = JdbcClient.create(dataSource);
		jdbc.sql("""
				insert into notebook (title, color, font, touched_on)
				values ('레이싱 게임', 'ORANGE', 'Jua', '2026-12-30')""").update();

		flyway.target("2").load().migrate();

		assertThat(jdbc.sql("select due_on from notebook").query(LocalDate.class).single()).isEqualTo("2027-01-02");
	}

}
