package io.github.minky5004.notebalhyo.window;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AppTrayTest {

	@TempDir
	Path dir;

	@Test
	void 아이콘_파일에_든_크기를_모두_읽는다() throws IOException {
		var icon = AppTray.readIcon(Files.readAllBytes(Path.of("packaging/note-balhyo.ico")));

		assertThat(icon.getResolutionVariants()).extracting(image -> image.getWidth(null))
			.startsWith(16, 20, 24, 32)
			.endsWith(256);
		assertThat(icon.getResolutionVariant(24, 24).getWidth(null)).isEqualTo(24);
	}

	@Test
	void 설정을_켠_실행에서만_아이콘을_만든다() {
		var runner = new ApplicationContextRunner().withUserConfiguration(AppWindow.class, AppTray.class)
			.withBean(SingleInstance.class, this::newInstance)
			.withPropertyValues("note-balhyo.data-dir=" + dir);

		runner.run(app -> assertThat(app).doesNotHaveBean(AppTray.class));
		runner.withPropertyValues("note-balhyo.open-window=true")
			.run(app -> assertThat(app).hasSingleBean(AppTray.class));
	}

	@Test
	void 첫_창이_열리는_중에_누른_아이콘은_창이_열린_뒤에_처리한다() throws Exception {
		var calls = new CopyOnWriteArrayList<String>();
		var opening = new CountDownLatch(1);
		var opened = new CountDownLatch(1);
		var tray = new AppTray(new AppWindow(dir.toString()) {
			@Override
			void open(String url) {
				opening.countDown();
				try {
					opened.await();
				}
				catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
				}
				calls.add("첫 창");
			}

			@Override
			void show(String url) {
				calls.add("아이콘");
			}
		}, newInstance());

		var start = Thread.ofVirtual().start(() -> assertThatNoException().isThrownBy(() -> tray.openFirstWindow("47821")));
		opening.await();
		var click = Thread.ofVirtual().start(() -> tray.showWindow("47821"));
		click.join(Duration.ofMillis(300));
		opened.countDown();
		start.join();
		click.join();

		assertThat(calls).containsExactly("첫 창", "아이콘");
	}

	private SingleInstance newInstance() {
		try {
			return new SingleInstance(dir);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}
