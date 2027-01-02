package io.github.minky5004.notebalhyo.notebook;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class Notebook {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String title;

	/** 준비된 색의 이름(ORANGE) 또는 직접 고른 색(#7b5ea7). */
	private String color;

	/** 만들 때 무작위로 정해져 그대로 남는 책등 글씨체. */
	private String font;

	/** 마지막으로 손댄 날. */
	private LocalDate touchedOn;

	/** 꺼낼 날. */
	private LocalDate dueOn;

	protected Notebook() {
	}

	Notebook(String title, String color, String font, LocalDate touchedOn, LocalDate dueOn) {
		this.title = title;
		this.color = color;
		this.font = font;
		this.touchedOn = touchedOn;
		this.dueOn = dueOn;
	}

	/** 바랜 색은 메모를 고칠 때만 돌아오므로 손댄 날은 그대로. */
	void change(String title, String color, LocalDate dueOn) {
		this.title = title;
		this.color = color;
		this.dueOn = dueOn;
	}

	Long getId() {
		return id;
	}

	String getTitle() {
		return title;
	}

	String getColor() {
		return color;
	}

	String getFont() {
		return font;
	}

	LocalDate getTouchedOn() {
		return touchedOn;
	}

	LocalDate getDueOn() {
		return dueOn;
	}

}
