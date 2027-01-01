package io.github.minky5004.notebalhyo.window;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;

/** 이미 열린 Edge 앱 창을 제목으로 찾아 다루는 윈도우 기능(user32). */
final class NativeWindow {

	private static final int SW_RESTORE = 9;

	private static final int WM_CLOSE = 0x0010;

	private static final SymbolLookup USER32 = SymbolLookup.libraryLookup("user32", Arena.global());

	private static final MethodHandle FIND = function("FindWindowExW", ValueLayout.ADDRESS, ValueLayout.ADDRESS,
			ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS);

	private static final MethodHandle IS_VISIBLE = function("IsWindowVisible", ValueLayout.JAVA_INT,
			ValueLayout.ADDRESS);

	private static final MethodHandle IS_MINIMIZED = function("IsIconic", ValueLayout.JAVA_INT, ValueLayout.ADDRESS);

	private static final MethodHandle SHOW = function("ShowWindow", ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
			ValueLayout.JAVA_INT);

	private static final MethodHandle TO_FRONT = function("SetForegroundWindow", ValueLayout.JAVA_INT,
			ValueLayout.ADDRESS);

	private static final MethodHandle POST = function("PostMessageW", ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
			ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG);

	private NativeWindow() {
	}

	/** 열린 창이 없으면 false. */
	static boolean bringToFront(String title) {
		List<MemorySegment> windows = find(title);
		if (windows.isEmpty()) {
			return false;
		}
		MemorySegment window = windows.getFirst();
		if ((int) call(IS_MINIMIZED, window) != 0) {
			call(SHOW, window, SW_RESTORE);
		}
		call(TO_FRONT, window);
		return true;
	}

	static void waitUntilOpen(String title, Duration limit) {
		long deadline = System.nanoTime() + limit.toNanos();
		while (find(title).isEmpty() && System.nanoTime() < deadline) {
			LockSupport.parkNanos(Duration.ofMillis(50).toNanos());
		}
	}

	/** 강제 종료가 아닌 X 를 누른 것과 같은 닫기. */
	static void close(String title) {
		find(title).forEach(window -> call(POST, window, WM_CLOSE, 0L, 0L));
	}

	private static List<MemorySegment> find(String title) {
		var windows = new ArrayList<MemorySegment>();
		try (var arena = Arena.ofConfined()) {
			// Edge · 크롬 창의 종류 이름 — 제목이 같은 폴더 창 제외
			var type = arena.allocateFrom("Chrome_WidgetWin_1", StandardCharsets.UTF_16LE);
			var name = arena.allocateFrom(title, StandardCharsets.UTF_16LE);
			var window = MemorySegment.NULL;
			while (!(window = (MemorySegment) call(FIND, MemorySegment.NULL, window, type, name))
				.equals(MemorySegment.NULL)) {
				if ((int) call(IS_VISIBLE, window) != 0) {
					windows.add(window);
				}
			}
		}
		return windows;
	}

	private static MethodHandle function(String name, ValueLayout result, ValueLayout... arguments) {
		return Linker.nativeLinker()
			.downcallHandle(USER32.findOrThrow(name), FunctionDescriptor.of(result, arguments));
	}

	private static Object call(MethodHandle function, Object... arguments) {
		try {
			return function.invokeWithArguments(arguments);
		}
		catch (Throwable ex) {
			throw new IllegalStateException("윈도우 기능 호출 실패", ex);
		}
	}

}
