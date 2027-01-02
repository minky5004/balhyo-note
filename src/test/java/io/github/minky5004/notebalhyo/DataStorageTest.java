package io.github.minky5004.notebalhyo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

class DataStorageTest {

	@TempDir
	Path dataDir;

	@Test
	void 껐다_켜도_저장한_내용이_남는다() {
		try (var app = start()) {
			var jdbc = app.getBean(JdbcClient.class);
			jdbc.sql("create table sample (title varchar(20))").update();
			jdbc.sql("insert into sample values ('레이싱 게임')").update();
		}

		assertThat(dataDir.resolve("note-balhyo.mv.db")).exists();

		try (var app = start()) {
			assertThat(app.getBean(JdbcClient.class).sql("select title from sample").query(String.class).single())
				.isEqualTo("레이싱 게임");
		}
	}

	@Test
	void 저장하자마자_강제로_꺼져도_남는다() {
		try (var app = start()) {
			var jdbc = app.getBean(JdbcClient.class);
			jdbc.sql("create table sample (title varchar(20))").update();
			jdbc.sql("insert into sample values ('레이싱 게임')").update();
			// 모아 둔 내용을 쓰지 않고 파일을 닫는 H2 명령
			jdbc.sql("shutdown immediately").update();
		}

		try (var app = start()) {
			assertThat(app.getBean(JdbcClient.class).sql("select title from sample").query(String.class).single())
				.isEqualTo("레이싱 게임");
		}
	}

	private ConfigurableApplicationContext start() {
		return new SpringApplicationBuilder(NoteBalhyoApplication.class).web(WebApplicationType.NONE)
			.run("--note-balhyo.data-dir=" + dataDir);
	}

}
