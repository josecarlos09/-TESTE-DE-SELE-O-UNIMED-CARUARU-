package com.kata_2.lista_tarefas.model;

import com.kata_2.lista_tarefas.enums.StatusTarefa;
import jakarta.persistence.*;
import org.springframework.hateoas.RepresentationModel;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade que representa uma Tarefa no sistema.
 *
 * Essa classe é mapeada para a tabela TB_TAREFA no banco de dados
 * e contém os dados principais de uma tarefa, como título, status
 * e datas de criação e atualização.
 *
 * Também estende RepresentationModel para suporte a HATEOAS,
 * permitindo adicionar links de navegação na resposta da API.
 */
@Entity
@Table(name = "TB_TAREFA")
public class TarefaModel extends RepresentationModel<TarefaModel> implements Serializable {

    /**
     * Identificador único da tarefa.
     * Gerado automaticamente pelo banco de dados.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID tarefaId;

    /**
     * Título ou nome da tarefa.
     * Representa a descrição principal do que deve ser feito.
     */
    private String titulo;

    /**
     * Status atual da tarefa.
     * Utiliza um enum (StatusTarefa) persistido como String no banco.
     *
     * Exemplos: PENDENTE, EM_ANDAMENTO, CONCLUIDA.
     */
    @Enumerated(EnumType.STRING)
    private StatusTarefa status;

    /**
     * Data e hora em que a tarefa foi criada no sistema.
     */
    private LocalDateTime dataCadastroTarefa;

    /**
     * Data e hora da última atualização da tarefa.
     * Atualizada sempre que houver modificação no registro.
     */
    private LocalDateTime dataAtualizacaoTarefa;

    // ─────────────────────────────────────────────
    // GETTERS E SETTERS
    // ─────────────────────────────────────────────

    public UUID getTarefaId() {
        return tarefaId;
    }

    public void setTarefaId(UUID tarefaId) {
        this.tarefaId = tarefaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public StatusTarefa getStatus() {
        return status;
    }

    public void setStatus(StatusTarefa status) {
        this.status = status;
    }

    public LocalDateTime getDataCadastroTarefa() {
        return dataCadastroTarefa;
    }

    public void setDataCadastroTarefa(LocalDateTime dataCadastroTarefa) {
        this.dataCadastroTarefa = dataCadastroTarefa;
    }

    public LocalDateTime getDataAtualizacaoTarefa() {
        return dataAtualizacaoTarefa;
    }

    public void setDataAtualizacaoTarefa(LocalDateTime dataAtualizacaoTarefa) {
        this.dataAtualizacaoTarefa = dataAtualizacaoTarefa;
    }
}