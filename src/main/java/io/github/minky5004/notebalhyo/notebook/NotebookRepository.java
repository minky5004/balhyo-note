package io.github.minky5004.notebalhyo.notebook;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface NotebookRepository extends JpaRepository<Notebook, Long> {

	List<Notebook> findAllByOrderByIdDesc();

}
