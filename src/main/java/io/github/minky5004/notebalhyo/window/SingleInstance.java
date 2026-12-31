package io.github.minky5004.notebalhyo.window;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

/** 프로그램을 하나만 켜는 잠금 파일. 갑자기 꺼져도 잠금은 윈도우가 푼다. 내용은 지금 쓰는 포트. */
class SingleInstance implements AutoCloseable {

	// 잠근 자리는 다른 실행이 읽지 못하는 윈도우 — 포트가 적힌 앞쪽을 피한 끝자리
	private static final long RUNNING = Long.MAX_VALUE - 1;

	private static final long OPENING_WINDOW = Long.MAX_VALUE - 2;

	private final FileChannel file;

	SingleInstance(Path dataDir) throws IOException {
		Files.createDirectories(dataDir);
		this.file = FileChannel.open(dataDir.resolve("note-balhyo.lock"), StandardOpenOption.CREATE,
				StandardOpenOption.READ, StandardOpenOption.WRITE);
	}

	boolean tryAcquire() throws IOException {
		try {
			if (this.file.tryLock(RUNNING, 1, false) == null) {
				return false;
			}
		}
		catch (OverlappingFileLockException ex) {
			return false;
		}
		clearPort();
		return true;
	}

	/** 연달아 켠 실행들이 창을 하나씩 열지 않게 하는 차례. */
	FileLock waitForTurn() throws IOException {
		return this.file.lock(OPENING_WINDOW, 1, false);
	}

	void writePort(String port) throws IOException {
		this.file.write(ByteBuffer.wrap(port.getBytes(StandardCharsets.US_ASCII)), 0);
	}

	void clearPort() throws IOException {
		this.file.truncate(0);
	}

	/** 켜는 중이거나 끄는 중이면 빈 값. */
	Optional<String> readPort() throws IOException {
		var buffer = ByteBuffer.allocate(5);
		this.file.read(buffer, 0);
		return Optional.of(new String(buffer.array(), 0, buffer.position(), StandardCharsets.US_ASCII))
			.filter(port -> !port.isEmpty());
	}

	@Override
	public void close() throws IOException {
		this.file.close();
	}

}
