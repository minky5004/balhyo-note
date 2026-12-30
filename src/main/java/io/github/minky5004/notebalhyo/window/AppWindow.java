package io.github.minky5004.notebalhyo.window;

import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 서버가 준비되면 첫 화면을 여는 창. 개발 실행 · 테스트에서는 열지 않는다. */
@Component
@ConditionalOnBooleanProperty("note-balhyo.open-window")
class AppWindow {

	private final Path profile;

	AppWindow(@Value("${note-balhyo.data-dir}") String dataDir) {
		this.profile = Path.of(dataDir, "edge-profile").toAbsolutePath();
	}

	@EventListener
	void open(ApplicationReadyEvent event) throws IOException {
		String port = event.getApplicationContext().getEnvironment().getRequiredProperty("local.server.port");
		new ProcessBuilder(command("http://127.0.0.1:" + port + "/", this.profile, findEdge(System.getenv())))
			.redirectOutput(Redirect.DISCARD)
			.redirectError(Redirect.DISCARD)
			.start();
	}

	static List<String> command(String url, Path profile, Optional<Path> edge) {
		return edge
			.map(path -> List.of(path.toString(), "--app=" + url, "--user-data-dir=" + profile, "--no-first-run",
					"--no-default-browser-check",
					// 새 프로필에 윈도우 계정으로 로그인해 즐겨찾기 · 암호까지 받아 오는 Edge 의 기본 동작 차단
					"--disable-features=msImplicitSignin", "--disable-sync",
					// Edge 가 앱 창의 크기를 기억하지 않아 열 때마다 지정
					"--window-size=1280,860"))
			.orElseGet(() -> List.of("rundll32", "url.dll,FileProtocolHandler", url));
	}

	static Optional<Path> findEdge(Map<String, String> env) {
		return Stream.of("ProgramFiles(x86)", "ProgramFiles", "LOCALAPPDATA")
			.map(env::get)
			.filter(Objects::nonNull)
			.map(folder -> Path.of(folder, "Microsoft", "Edge", "Application", "msedge.exe"))
			.filter(Files::isRegularFile)
			.findFirst();
	}

}
