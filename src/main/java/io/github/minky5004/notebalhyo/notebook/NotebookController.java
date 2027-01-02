package io.github.minky5004.notebalhyo.notebook;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notebooks")
class NotebookController {

	private static final String COLOR = "WHITE|YELLOW|BLACK|ORANGE|GREEN|PINK|BLUE|#[0-9a-f]{6}";

	private final NotebookService service;

	NotebookController(NotebookService service) {
		this.service = service;
	}

	@GetMapping
	List<NotebookResponse> findAll() {
		return service.findAll().stream().map(NotebookResponse::from).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	NotebookResponse create(@Valid @RequestBody CreateRequest request) {
		return NotebookResponse.from(service.create(request.title(), request.color(), request.font(), request.dueOn()));
	}

	@PutMapping("/{id}")
	NotebookResponse update(@PathVariable long id, @Valid @RequestBody UpdateRequest request) {
		return NotebookResponse.from(service.update(id, request.title(), request.color(), request.dueOn()));
	}

	record CreateRequest(@NotBlank @Size(max = 30) String title, @NotNull @Pattern(regexp = COLOR) String color,
			@NotBlank @Size(max = 50) String font, @NotNull LocalDate dueOn) {
	}

	record UpdateRequest(@NotBlank @Size(max = 30) String title, @NotNull @Pattern(regexp = COLOR) String color,
			@NotNull LocalDate dueOn) {
	}

	record NotebookResponse(Long id, String title, String color, String font, LocalDate touchedOn, LocalDate dueOn) {

		static NotebookResponse from(Notebook notebook) {
			return new NotebookResponse(notebook.getId(), notebook.getTitle(), notebook.getColor(), notebook.getFont(),
					notebook.getTouchedOn(), notebook.getDueOn());
		}

	}

}
