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
		if (!dueOn.isAfter(today)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "꺼낼 날은 내일부터");
		}
		return notebooks.save(new Notebook(title.strip(), color, font, today, dueOn));
	}

}
