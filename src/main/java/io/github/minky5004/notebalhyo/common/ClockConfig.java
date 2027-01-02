package io.github.minky5004.notebalhyo.common;

import java.time.Clock;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 오늘 날짜를 얻는 유일한 자리. */
@Configuration
class ClockConfig {

	@Bean
	Clock clock(Optional<DayShift> dayShift) {
		var clock = Clock.systemDefaultZone();
		return dayShift.map(shift -> shift.applyTo(clock)).orElse(clock);
	}

}
