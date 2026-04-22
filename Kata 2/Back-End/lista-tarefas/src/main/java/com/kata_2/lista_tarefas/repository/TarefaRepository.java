package com.kata_2.lista_tarefas.repository;

import com.kata_2.lista_tarefas.enums.StatusTarefa;
import com.kata_2.lista_tarefas.model.TarefaModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface TarefaRepository extends JpaRepository<TarefaModel, UUID> , JpaSpecificationExecutor<TarefaModel> {

    boolean existsByTitulo(String titulo);
}
