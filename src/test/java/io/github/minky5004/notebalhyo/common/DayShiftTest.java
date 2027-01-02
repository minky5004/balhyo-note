package io.github.minky5004.notebalhyo.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class DayShiftTest {

	@Nested
	@WebMvcTest({ TodayController.class, DayShiftController.class })
	@Import({ ClockConfig.class, DayShift.class })
	class 개발_실행 {

		@Autowired
		MockMvc mockMvc;

		@AfterEach
		void reset() throws Exception {
			mockMvc.perform(delete("/api/today/shift"));
		}

		@Test
		void 처음에는_진짜_오늘이다() throws Exception {
			mockMvc.perform(get("/api/today"))
				.andExpect(jsonPath("$.today").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.shiftedDays").value(0));
		}

		@Test
		void 누른_만큼_더해서_넘기고_진짜_오늘로_돌아온다() throws Exception {
			shift(1).andExpect(status().isOk());
			shift(7).andExpect(jsonPath("$.today").value(LocalDate.now().plusDays(8).toString()))
				.andExpect(jsonPath("$.shiftedDays").value(8));
			mockMvc.perform(get("/api/today"))
				.andExpect(jsonPath("$.today").value(LocalDate.now().plusDays(8).toString()));

			mockMvc.perform(delete("/api/today/shift"))
				.andExpect(jsonPath("$.today").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.shiftedDays").value(0));
		}

		@ParameterizedTest
		@ValueSource(ints = { 0, -1, 366 })
		void 하루에서_1년까지만_넘긴다(int days) throws Exception {
			shift(days).andExpect(status().isBadRequest());
		}

		private ResultActions shift(int days) throws Exception {
			return mockMvc.perform(post("/api/today/shift").param("days", String.valueOf(days)));
		}

	}

	@Nested
	@WebMvcTest({ TodayController.class, DayShiftController.class })
	@Import({ ClockConfig.class, DayShift.class })
	@TestPropertySource(properties = "note-balhyo.open-window=true")
	class 설치한_프로그램 {

		@Autowired
		MockMvc mockMvc;

		@Test
		void 날짜를_넘기지_못한다() throws Exception {
			mockMvc.perform(post("/api/today/shift").param("days", "7")).andExpect(status().isNotFound());
			mockMvc.perform(get("/api/today"))
				.andExpect(jsonPath("$.today").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.shiftedDays").isEmpty());
		}

	}

}
