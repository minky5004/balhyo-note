package io.github.minky5004.notebalhyo.notebook;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import jakarta.persistence.EntityManager;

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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NotebookControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	EntityManager entityManager;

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

	@Test
	void 꺼낼_날은_내일부터_받는다() throws Exception {
		createDueOn("\"2027-01-03\"").andExpect(status().isCreated()).andExpect(jsonPath("$.dueOn").value("2027-01-03"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"2027-01-02\"", "\"2027-01-01\"", "\"2027-02-30\"", "\"\"", "null" })
	void 오늘이나_지난_날짜와_없는_날짜를_거절한다(String dueOn) throws Exception {
		createDueOn(dueOn).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/notebooks")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void 제목과_색과_꺼낼_날을_고치고_글씨체와_손댄_날은_그대로_둔다() throws Exception {
		long id = saved(LocalDate.of(2027, 1, 5));

		update(id, " 새 제목 ", "#7b5ea7", "2027-02-10").andExpect(status().isOk());

		entityManager.flush();
		entityManager.clear();
		mockMvc.perform(get("/api/notebooks"))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].title").value("새 제목"))
			.andExpect(jsonPath("$[0].color").value("#7b5ea7"))
			.andExpect(jsonPath("$[0].dueOn").value("2027-02-10"))
			.andExpect(jsonPath("$[0].font").value("Jua"))
			.andExpect(jsonPath("$[0].touchedOn").value("2026-12-20"));
	}

	@Test
	void 꺼낼_날이_지난_노트도_날짜를_그대로_두면_고친다() throws Exception {
		long id = saved(LocalDate.of(2027, 1, 1));

		update(id, "새 제목", "BLUE", "2027-01-01").andExpect(status().isOk());
		update(id, "새 제목", "BLUE", "2027-01-02").andExpect(status().isBadRequest());
	}

	@Test
	void 새_노트와_같은_기준으로_거절한다() throws Exception {
		long id = saved(LocalDate.of(2027, 1, 5));

		update(id, "  ", "BLUE", "2027-01-05").andExpect(status().isBadRequest());
		update(id, "가".repeat(31), "BLUE", "2027-01-05").andExpect(status().isBadRequest());
		update(id, "새 제목", "PURPLE", "2027-01-05").andExpect(status().isBadRequest());
	}

	@Test
	void 없는_노트는_고치지_못한다() throws Exception {
		update(999, "새 제목", "BLUE", "2027-01-05").andExpect(status().isNotFound());
	}

	private long saved(LocalDate dueOn) {
		var notebook = new Notebook("레이싱 게임", "ORANGE", "Jua", LocalDate.of(2026, 12, 20), dueOn);
		entityManager.persist(notebook);
		return notebook.getId();
	}

	private ResultActions update(long id, String title, String color, String dueOn) throws Exception {
		return mockMvc.perform(MockMvcRequestBuilders.put("/api/notebooks/" + id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"title": "%s", "color": "%s", "dueOn": "%s"}""".formatted(title, color, dueOn)));
	}

	private ResultActions create(String title, String color, String font) throws Exception {
		return post(title, color, font, "\"2027-01-05\"");
	}

	private ResultActions createDueOn(String dueOn) throws Exception {
		return post("레이싱 게임", "BLUE", "Jua", dueOn);
	}

	private ResultActions post(String title, String color, String font, String dueOn) throws Exception {
		return mockMvc.perform(MockMvcRequestBuilders.post("/api/notebooks")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"title": "%s", "color": "%s", "font": "%s", "dueOn": %s}""".formatted(title, color, font, dueOn)));
	}

}
