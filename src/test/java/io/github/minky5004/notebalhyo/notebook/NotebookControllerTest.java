package io.github.minky5004.notebalhyo.notebook;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NotebookControllerTest {

	@Autowired
	MockMvc mockMvc;

	@TestBean
	Clock clock;

	/** 세계 표준시로는 아직 1월 1일인 시각. */
	static Clock clock() {
		return Clock.fixed(Instant.parse("2027-01-01T15:00:00Z"), ZoneId.of("Asia/Seoul"));
	}

	@Test
	void 오늘_날짜는_쓰는_컴퓨터의_시간을_따른다() throws Exception {
		mockMvc.perform(get("/api/today")).andExpect(status().isOk()).andExpect(jsonPath("$.today").value("2027-01-02"));
	}

	@Test
	void 만든_노트가_책장_맨_앞에_꽂힌다() throws Exception {
		create("레이싱 게임", "ORANGE", "Jua").andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.touchedOn").value("2027-01-02"));
		create("  혼밥 지도 ", "WHITE", "Gugi").andExpect(status().isCreated());

		mockMvc.perform(get("/api/notebooks"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].title", contains("혼밥 지도", "레이싱 게임")))
			.andExpect(jsonPath("$[*].color", contains("WHITE", "ORANGE")))
			.andExpect(jsonPath("$[*].font", contains("Gugi", "Jua")));
	}

	@Test
	void 제목은_30자까지_받는다() throws Exception {
		create("가".repeat(30), "BLUE", "Jua").andExpect(status().isCreated());
		create("가".repeat(31), "BLUE", "Jua").andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void 빈_제목을_거절한다(String title) throws Exception {
		create(title, "BLUE", "Jua").andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/notebooks")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void 직접_고른_색을_그대로_저장한다() throws Exception {
		create("레이싱 게임", "#7b5ea7", "Jua").andExpect(status().isCreated())
			.andExpect(jsonPath("$.color").value("#7b5ea7"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "PURPLE", "#7b5ea", "#7b5ea7;", "" })
	void 없는_색을_거절한다(String color) throws Exception {
		create("레이싱 게임", color, "Jua").andExpect(status().isBadRequest());
	}

	private ResultActions create(String title, String color, String font) throws Exception {
		return mockMvc.perform(post("/api/notebooks").contentType(MediaType.APPLICATION_JSON).content("""
				{"title": "%s", "color": "%s", "font": "%s"}""".formatted(title, color, font)));
	}

}
