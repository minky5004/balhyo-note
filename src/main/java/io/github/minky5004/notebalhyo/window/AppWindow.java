package io.github.minky5004.notebalhyo.window;

import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

/** 첫 화면을 보여 주는 창. 개발 실행 · 테스트에서는 열지 않는다. */
@Component
@ConditionalOnBooleanProperty("note-balhyo.open-window")
class AppWindow {

	private static final Logger log = LoggerFactory.getLogger(AppWindow.class);

	// index.html 의 title — 열린 창을 찾는 값
	private static final String TITLE = "노트 발효";

	private final Path profile;

	AppWindow(@Value("${note-balhyo.data-dir}") String dataDir) {
		this.profile = Path.of(dataDir, "edge-profile").toAbsolutePath();
	}

	static String url(String port) {
		return "http://127.0.0.1:" + port + "/";
	}

	/** 창이 나타날 때까지 기다린다 — 그 전에 또 누르면 창이 두 개 열린다. */
	void open(String url) throws IOException {
		open(url, findEdge(System.getenv()));
	}

	void open(String url, Optional<Path> edge) throws IOException {
		try {
			run(command(url, this.profile, edge));
		}
		catch (IOException ex) {
			if (edge.isEmpty()) {
				throw ex;
			}
			log.warn("Edge 실행 실패 — 기본 브라우저로 열기", ex);
			run(command(url, this.profile, Optional.empty()));
			return;
		}
		if (edge.isPresent()) {
			NativeWindow.waitUntilOpen(TITLE, Duration.ofSeconds(5));
		}
	}

	void run(List<String> command) throws IOException {
		new ProcessBuilder(command).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD).start();
	}

	/** 열린 창이 있으면 앞으로, 없으면 새로. */
	void show(String url) {
		try {
			if (!NativeWindow.bringToFront(TITLE)) {
				open(url);
			}
		}
		// 화면 쪽 스레드에서 던지면 로그 파일에 남지 않는 오류
		catch (IOException | RuntimeException ex) {
			log.error("노트 창 열기 실패", ex);
		}
	}

	void close() {
		NativeWindow.close(TITLE);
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
