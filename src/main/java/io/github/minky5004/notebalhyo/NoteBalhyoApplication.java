package io.github.minky5004.notebalhyo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import io.github.minky5004.notebalhyo.window.DesktopLauncher;

@SpringBootApplication
public class NoteBalhyoApplication {

	public static void main(String[] args) throws Exception {
		var app = new SpringApplication(NoteBalhyoApplication.class);
		if (DesktopLauncher.prepare(app)) {
			app.run(args);
		}
	}

}
