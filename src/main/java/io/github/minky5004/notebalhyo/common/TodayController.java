package io.github.minky5004.notebalhyo.common;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TodayController {

	private final Clock clock;

	private final Optional<DayShift> dayShift;

	TodayController(Clock clock, Optional<DayShift> dayShift) {
		this.clock = clock;
		this.dayShift = dayShift;
	}

	@GetMapping("/api/today")
	Today today() {
		return new Today(LocalDate.now(clock), dayShift.map(DayShift::days).orElse(null));
	}

	/** shiftedDays — 개발 실행에서 넘긴 날수 · 넘길 수 없는 설치한 프로그램은 null */
	record Today(LocalDate today, Integer shiftedDays) {
	}

}
