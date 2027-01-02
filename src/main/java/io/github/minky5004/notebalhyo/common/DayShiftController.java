package io.github.minky5004.notebalhyo.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.minky5004.notebalhyo.common.TodayController.Today;

@RestController
@RequestMapping("/api/today/shift")
@ConditionalOnBooleanProperty(name = "note-balhyo.open-window", havingValue = false, matchIfMissing = true)
class DayShiftController {

	private final DayShift dayShift;

	private final TodayController today;

	DayShiftController(DayShift dayShift, TodayController today) {
		this.dayShift = dayShift;
		this.today = today;
	}

	@PostMapping
	Today add(@RequestParam @Min(1) @Max(365) int days) {
		dayShift.add(days);
		return today.today();
	}

	@DeleteMapping
	Today reset() {
		dayShift.reset();
		return today.today();
	}

}
