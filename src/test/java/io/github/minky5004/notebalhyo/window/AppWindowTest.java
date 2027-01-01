package io.github.minky5004.notebalhyo.window;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AppWindowTest {

	private static final String URL = "http://127.0.0.1:8080/";

	@TempDir
	Path dir;

	@Test
	void Edge가_있으면_전용_프로필의_주소창_없는_창으로_연다() {
		Path edge = dir.resolve("msedge.exe");
		Path profile = dir.resolve("edge-profile");

		assertThat(AppWindow.command(URL, profile, Optional.of(edge))).startsWith(edge.toString())
			.contains("--app=" + URL, "--user-data-dir=" + profile, "--window-size=1280,860");
	}

	@Test
	void 윈도우_계정으로_로그인하거나_동기화하지_않는다() {
		assertThat(AppWindow.command(URL, dir, Optional.of(dir.resolve("msedge.exe"))))
			.contains("--disable-features=msImplicitSignin", "--disable-sync");
	}

	@Test
	void Edge가_없으면_기본_브라우저로_연다() {
		assertThat(AppWindow.command(URL, dir, Optional.empty())).containsExactly("rundll32",
				"url.dll,FileProtocolHandler", URL);
	}

	@Test
	void Edge를_실행하지_못하면_기본_브라우저로_연다() throws IOException {
		var commands = new ArrayList<List<String>>();
		var window = new AppWindow(dir.toString()) {
			@Override
			void run(List<String> command) throws IOException {
				commands.add(command);
				if (commands.size() == 1) {
					throw new IOException("막힌 Edge");
				}
			}
		};

		window.open(URL, Optional.of(dir.resolve("msedge.exe")));

		assertThat(commands).hasSize(2).last().isEqualTo(AppWindow.command(URL, dir, Optional.empty()));
	}

	@Test
	void 설치된_폴더에서_Edge를_찾는다() throws IOException {
		Path edge = dir.resolve("Microsoft/Edge/Application/msedge.exe");
		Files.createDirectories(edge.getParent());
		Files.createFile(edge);

		assertThat(AppWindow.findEdge(Map.of("ProgramFiles", dir.toString()))).contains(edge);
		assertThat(AppWindow.findEdge(Map.of("ProgramFiles", dir.resolve("none").toString()))).isEmpty();
	}

	@Test
	void 설정을_켠_실행에서만_창을_연다() {
		var runner = new ApplicationContextRunner().withUserConfiguration(AppWindow.class)
			.withPropertyValues("note-balhyo.data-dir=" + dir);

		runner.run(app -> assertThat(app).doesNotHaveBean(AppWindow.class));
		runner.withPropertyValues("note-balhyo.open-window=true")
			.run(app -> assertThat(app).hasSingleBean(AppWindow.class));
	}

}
