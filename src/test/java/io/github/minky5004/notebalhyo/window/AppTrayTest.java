package io.github.minky5004.notebalhyo.window;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

	private SingleInstance newInstance() {
		try {
			return new SingleInstance(dir);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}
