package com.kata_1.ordenada_fila.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.kata_1.ordenada_fila.dtos.PacienteRecordDto;
import com.kata_1.ordenada_fila.models.PacienteModel;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PacienteService {

    // Buscar paciente por ID
    Optional<PacienteModel> findById(UUID pacienteId);

    // Deletar registro de paciente
    PacienteModel deletePaciente(PacienteModel pacienteModel);

    // Salvar registro de paciente
    PacienteModel savePaciente(PacienteRecordDto pacienteRecordDto);

    // Atualizar dados do paciente
    PacienteModel updatePaciente(PacienteModel pacienteModel, PacienteRecordDto pacienteRecordDto);

    // Listar todos os pacientes com paginação e filtros
    Page<PacienteModel> findAll(Pageable pageable);

    //Listar pacientes ordenados por prioridade
    List<PacienteModel> findAllOrdenado();

    // Verifica se já existe paciente com o nome
    boolean existsByNome(String nome);
}