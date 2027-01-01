package io.github.minky5004.notebalhyo.window;

import java.awt.AWTException;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BaseMultiResolutionImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 창을 닫아도 남는 작업 표시줄의 작은 아이콘. 프로그램을 끄는 유일한 자리. 켜는 중에 누른 아이콘은 첫 창이 열린 뒤에
 * 처리한다 — 그 전이면 창을 찾지 못해 하나 더 열거나 닫지 못한다.
 */
@Component
@ConditionalOnBooleanProperty("note-balhyo.open-window")
class AppTray {

	private static final Logger log = LoggerFactory.getLogger(AppTray.class);

	private final AppWindow window;

	private final SingleInstance instance;

	AppTray(AppWindow window, SingleInstance instance) {
		this.window = window;
		this.instance = instance;
	}

	// 아이콘을 만들지 못하면 끌 방법이 없는 프로그램 — 창보다 먼저 만들고 실패하면 함께 종료
	@EventListener
	synchronized void start(ApplicationReadyEvent event) throws IOException, AWTException {
		String port = event.getApplicationContext().getEnvironment().getRequiredProperty("local.server.port");
		SystemTray.getSystemTray().add(createIcon(port));
		openFirstWindow(port);
	}

	synchronized void openFirstWindow(String port) throws IOException {
		this.window.open(AppWindow.url(port));
		this.instance.writePort(port);
	}

	synchronized void showWindow(String port) {
		this.window.show(AppWindow.url(port));
	}

	private synchronized void quit(TrayIcon icon) {
		// 끄는 동안 다시 켠 실행이 꺼질 서버로 창을 열지 않고 기다리는 표시
		try {
			this.instance.clearPort();
		}
		catch (IOException ex) {
			log.warn("포트 기록 지우기 실패", ex);
		}
		SystemTray.getSystemTray().remove(icon);
		this.window.close();
		System.exit(0);
	}

	private TrayIcon createIcon(String port) throws IOException {
		var open = new MenuItem("노트 열기");
		open.addActionListener(_ -> showWindow(port));
		var quit = new MenuItem("완전히 끄기");
		var menu = new PopupMenu();
		menu.add(open);
		menu.addSeparator();
		menu.add(quit);

		var icon = new TrayIcon(readIcon(new ClassPathResource("static/favicon.ico").getContentAsByteArray()),
				"노트 발효", menu);
		icon.setImageAutoSize(true);
		icon.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				// 두 번 눌러도 창은 한 번만
				if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 1) {
					showWindow(port);
				}
			}
		});
		quit.addActionListener(_ -> quit(icon));
		return icon;
	}

	/** ImageIO 가 읽지 못하는 ico — 안에 든 크기별 PNG 를 꺼내 화면 배율에 맞는 크기를 고르게 한다. */
	static BaseMultiResolutionImage readIcon(byte[] ico) throws IOException {
		var buffer = ByteBuffer.wrap(ico).order(ByteOrder.LITTLE_ENDIAN);
		var images = new Image[buffer.getShort(4)];
		for (int i = 0; i < images.length; i++) {
			int entry = 6 + 16 * i;
			images[i] = ImageIO
				.read(new ByteArrayInputStream(ico, buffer.getInt(entry + 12), buffer.getInt(entry + 8)));
		}
		return new BaseMultiResolutionImage(images);
	}

}
