package com.kata_2.lista_tarefas.dto;

import com.fasterxml.jackson.annotation.JsonView;
import com.kata_2.lista_tarefas.enums.StatusTarefa;
import jakarta.validation.constraints.NotBlank;

public record TarefaRecordDTO(

        @NotBlank(groups = TarefaView.RegistroTarefa.class, message = "O campo nome é obrigatório!")
        @JsonView({TarefaView.RegistroTarefa.class, TarefaView.AtualizarTarefa.class})
        String titulo,

        @NotBlank(groups = TarefaView.RegistroTarefa.class, message = "O campo nome é obrigatório!")
        @JsonView({TarefaView.RegistroTarefa.class, TarefaView.AtualizarTarefa.class})
        StatusTarefa status) {

    /**
     * Views para controle de serialização e validação
     */
    public interface TarefaView {
        interface RegistroTarefa {}
        interface AtualizarTarefa {}
    }
}