package io.github.minky5004.notebalhyo.window;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SingleInstanceTest {

	@TempDir
	Path dir;

	@Test
	void 켜져_있는_동안에는_하나만_차지한다() throws IOException {
		Path dataDir = dir.resolve("없던 폴더");

		try (var first = new SingleInstance(dataDir); var second = new SingleInstance(dataDir)) {
			assertThat(first.tryAcquire()).isTrue();
			assertThat(second.tryAcquire()).isFalse();
			first.close();
			assertThat(second.tryAcquire()).isTrue();
		}
	}

	@Test
	void 켜진_프로그램의_포트를_다음_실행이_읽는다() throws IOException {
		try (var first = new SingleInstance(dir); var second = new SingleInstance(dir)) {
			first.tryAcquire();
			assertThat(second.readPort()).isEmpty();

			first.writePort("47821");
			assertThat(second.readPort()).contains("47821");

			first.clearPort();
			assertThat(second.readPort()).isEmpty();
		}
	}

	@Test
	void 갑자기_꺼져_남은_포트는_다시_켤_때_지운다() throws IOException {
		Files.writeString(dir.resolve("note-balhyo.lock"), "12345");

		try (var instance = new SingleInstance(dir)) {
			instance.tryAcquire();
			assertThat(instance.readPort()).isEmpty();
		}
	}

	@Test
	void 사용_중인_포트_대신_빈_포트를_고른다() throws IOException {
		int port;
		try (var used = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			port = used.getLocalPort();
			assertThat(DesktopLauncher.choosePort(port)).isZero();
		}
		assertThat(DesktopLauncher.choosePort(port)).isEqualTo(port);
	}

}
