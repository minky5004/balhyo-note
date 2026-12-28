package io.github.minky5004.notebalhyo.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {

	@GetMapping("/api/status")
	public String status() {
		return "노트 발효 서버 실행 중";
	}

}
