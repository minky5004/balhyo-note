package io.github.minky5004.notebalhyo.common;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 오늘 날짜를 얻는 유일한 자리. */
@Configuration
class ClockConfig {

	@Bean
	Clock clock() {
		return Clock.systemDefaultZone();
	}

}
