package io.github.minky5004.notebalhyo.window;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.time.Duration;

import org.springframework.boot.SpringApplication;
import org.springframework.core.env.StandardEnvironment;

/** 포장한 프로그램을 켤 때 서버보다 먼저 하는 일 — 이미 켜져 있으면 그 창만 열고, 아니면 쓸 포트를 정한다. */
public final class DesktopLauncher {

	private static final Duration STARTUP_LIMIT = Duration.ofSeconds(30);

	private DesktopLauncher() {
	}

	/** 서버를 켜야 하면 true. 개발 실행은 언제나 true. */
	public static boolean prepare(SpringApplication app) throws IOException, InterruptedException {
		var env = new StandardEnvironment();
		if (!env.getProperty("note-balhyo.open-window", Boolean.class, false)) {
			return true;
		}
		String dataDir = env.getRequiredProperty("note-balhyo.data-dir");
		var instance = new SingleInstance(Path.of(dataDir));
		long deadline = System.nanoTime() + STARTUP_LIMIT.toNanos();
		while (!instance.tryAcquire()) {
			var port = instance.readPort();
			if (port.isPresent()) {
				try (var _ = instance.waitForTurn()) {
					new AppWindow(dataDir).show(AppWindow.url(port.get()));
				}
				return false;
			}
			if (System.nanoTime() > deadline) {
				return false;
			}
			Thread.sleep(100);
		}
		System.setProperty("server.port",
				String.valueOf(choosePort(env.getRequiredProperty("server.port", Integer.class))));
		app.addInitializers(context -> context.getBeanFactory().registerSingleton("singleInstance", instance));
		return true;
	}

	/** 쓸 수 없는 포트면 0 — 서버가 비어 있는 포트를 고르는 값. */
	static int choosePort(int preferred) {
		try (var _ = new ServerSocket(preferred, 1, InetAddress.getLoopbackAddress())) {
			return preferred;
		}
		catch (IOException ex) {
			return 0;
		}
	}

}
