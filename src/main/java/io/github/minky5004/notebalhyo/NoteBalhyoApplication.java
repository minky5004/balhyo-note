package io.github.minky5004.notebalhyo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import io.github.minky5004.notebalhyo.window.DesktopLauncher;

@SpringBootApplication
public class NoteBalhyoApplication {

	public static void main(String[] args) throws Exception {
		var app = new SpringApplication(NoteBalhyoApplication.class);
		if (DesktopLauncher.prepare(app)) {
			try {
				app.run(args);
			}
			// 이유는 Spring 이 로그에 남긴 뒤 — 그냥 두면 작은 아이콘이 서버 없는 프로그램을 붙잡는 상태
			catch (RuntimeException ex) {
				System.exit(1);
			}
		}
	}

}
