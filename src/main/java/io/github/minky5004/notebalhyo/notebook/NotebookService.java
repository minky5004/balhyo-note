package io.github.minky5004.notebalhyo.notebook;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class NotebookService {

	private final NotebookRepository notebooks;

	private final Clock clock;

	NotebookService(NotebookRepository notebooks, Clock clock) {
		this.notebooks = notebooks;
		this.clock = clock;
	}

	/** 새로 만든 노트부터. */
	List<Notebook> findAll() {
		return notebooks.findAllByOrderByIdDesc();
	}

	@Transactional
	Notebook create(String title, String color, String font, LocalDate dueOn) {
		var today = LocalDate.now(clock);
		requireFuture(dueOn, today);
		return notebooks.save(new Notebook(title.strip(), color, font, today, dueOn));
	}

	@Transactional
	Notebook update(long id, String title, String color, LocalDate dueOn) {
		var notebook = notebooks.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		// 꺼낼 날이 이미 지난 노트의 제목 · 색만 고치는 경우
		if (!dueOn.equals(notebook.getDueOn())) {
			requireFuture(dueOn, LocalDate.now(clock));
		}
		notebook.change(title.strip(), color, dueOn);
		return notebook;
	}

	private static void requireFuture(LocalDate dueOn, LocalDate today) {
		if (!dueOn.isAfter(today)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "꺼낼 날은 내일부터");
		}
	}

}
