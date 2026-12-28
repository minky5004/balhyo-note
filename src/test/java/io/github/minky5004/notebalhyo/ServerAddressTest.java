package io.github.minky5004.notebalhyo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;

@SpringBootTest
class ServerAddressTest {

	@Autowired
	ServerProperties server;

	@Test
	void 이_컴퓨터에서만_접속할_수_있다() {
		assertThat(server.getAddress()).isNotNull().matches(InetAddress::isLoopbackAddress);
	}

}
