package io.github.minky5004.notebalhyo.common;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TodayController {

	private final Clock clock;

	TodayController(Clock clock) {
		this.clock = clock;
	}

	@GetMapping("/api/today")
	Today today() {
		return new Today(LocalDate.now(clock));
	}

	record Today(LocalDate today) {
	}

}
