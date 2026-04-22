package com.kata_2.lista_tarefas.service;

import com.kata_2.lista_tarefas.dto.TarefaRecordDTO;
import com.kata_2.lista_tarefas.model.TarefaModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface TarefaService {

    // Busca uma tarefa pelo ID informado. Retorna Optional para evitar NullPointerException.
    Optional<TarefaModel> findById(UUID usuarioId);

    // Retorna todas as tarefas de forma paginada, permitindo controle de tamanho e página.
    Page<TarefaModel> findAll(Pageable pageable);

    // Registra uma nova tarefa no sistema a partir dos dados recebidos no DTO.
    TarefaModel registrarTarefa(TarefaRecordDTO tarefaRecordDTO);

    // Atualiza os dados de uma tarefa existente com base no DTO enviado.
    TarefaModel updateTarefa(TarefaModel tarefaModel, TarefaRecordDTO tarefaRecordDTO);

    // Remove uma tarefa do sistema e retorna a entidade removida.
    TarefaModel deleteTarefa(TarefaModel tarefaModel);

    // Verifica se já existe uma tarefa com o mesmo título no banco de dados.
    boolean existByTitulo(String titulo);
}