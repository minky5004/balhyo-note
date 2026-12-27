package io.github.minky5004.balhyonote.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {

	@GetMapping("/api/status")
	public String status() {
		return "발효 노트 서버 실행 중";
	}

}
