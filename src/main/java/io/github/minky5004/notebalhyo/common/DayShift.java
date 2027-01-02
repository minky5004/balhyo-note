package io.github.minky5004.notebalhyo.common;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

/** 개발 실행에서만 앞으로 넘기는 날짜. 저장하지 않아 껐다 켜면 진짜 오늘. */
@Component
@ConditionalOnBooleanProperty(name = "note-balhyo.open-window", havingValue = false, matchIfMissing = true)
class DayShift {

	private volatile int days;

	int days() {
		return days;
	}

	synchronized void add(int more) {
		days += more;
	}

	synchronized void reset() {
		days = 0;
	}

	Clock applyTo(Clock base) {
		return new ShiftedClock(base);
	}

	private final class ShiftedClock extends Clock {

		private final Clock base;

		private ShiftedClock(Clock base) {
			this.base = base;
		}

		@Override
		public ZoneId getZone() {
			return base.getZone();
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return new ShiftedClock(base.withZone(zone));
		}

		@Override
		public Instant instant() {
			return base.instant().atZone(getZone()).plusDays(days).toInstant();
		}

	}

}
