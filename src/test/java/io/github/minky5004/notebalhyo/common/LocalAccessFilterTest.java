package io.github.minky5004.notebalhyo.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StatusController.class)
class LocalAccessFilterTest {

	@Autowired
	MockMvc mockMvc;

	@ParameterizedTest
	@ValueSource(strings = { "http://127.0.0.1:47821", "http://localhost:8080" })
	void 내_컴퓨터_주소로_연_화면의_요청을_받는다(String address) throws Exception {
		mockMvc.perform(get(address + "/api/status").header("Sec-Fetch-Site", "same-origin").header("Origin", address))
			.andExpect(status().isOk());
	}

	@Test
	void 주소를_직접_연_요청을_받는다() throws Exception {
		mockMvc.perform(get("/api/status").header("Sec-Fetch-Site", "none")).andExpect(status().isOk());
	}

	@Test
	void 브라우저가_아닌_프로그램의_요청을_받는다() throws Exception {
		mockMvc.perform(get("/api/status")).andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "cross-site", "same-site" })
	void 다른_웹사이트의_요청을_거절한다(String site) throws Exception {
		mockMvc.perform(get("/api/status").header("Sec-Fetch-Site", site)).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/status").header("Sec-Fetch-Site", site)).andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@ValueSource(strings = { "https://example.com", "http://127.0.0.1:3000", "null" })
	void 출처_구분이_없는_브라우저는_Origin으로_거절한다(String origin) throws Exception {
		mockMvc.perform(post("http://127.0.0.1:47821/api/status").header("Origin", origin))
			.andExpect(status().isForbidden());
	}

	@Test
	void 내_컴퓨터로_연결되게_속인_주소를_거절한다() throws Exception {
		mockMvc.perform(get("http://example.com:47821/api/status").header("Sec-Fetch-Site", "same-origin"))
			.andExpect(status().isForbidden());
	}

}
