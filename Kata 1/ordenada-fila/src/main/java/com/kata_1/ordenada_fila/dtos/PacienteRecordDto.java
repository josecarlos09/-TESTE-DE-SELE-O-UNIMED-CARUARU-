package com.kata_1.ordenada_fila.dtos;

import com.fasterxml.jackson.annotation.JsonView;
import com.kata_1.ordenada_fila.enums.NivelUrgencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;

/**
 * DTO (Data Transfer Object) para representar os dados de um paciente.
 * Utilizado para entrada de dados nas operações da API.
 */
public record PacienteRecordDto(

        @NotBlank(groups = PacienteView.RegistroPaciente.class, message = "O campo nome é obrigatório!")
        @JsonView({PacienteView.RegistroPaciente.class, PacienteView.AtualizarPaciente.class})
        String nome,

        @NotNull(groups = PacienteView.RegistroPaciente.class, message = "A data de nascimento é obrigatória!")
        @Past(groups = PacienteView.RegistroPaciente.class, message = "A data de nascimento deve ser no passado!")
        @JsonView({PacienteView.RegistroPaciente.class, PacienteView.AtualizarPaciente.class})
        LocalDate dataNasc,

        @NotNull(groups = PacienteView.RegistroPaciente.class, message = "Informe o nível de urgência!")
        @JsonView({PacienteView.RegistroPaciente.class, PacienteView.AtualizarPaciente.class})
        NivelUrgencia urgenciaOriginal
) {

    /**
     * Views para controle de serialização e validação
     */
    public interface PacienteView {
        interface RegistroPaciente {}
        interface AtualizarPaciente {}
    }
}