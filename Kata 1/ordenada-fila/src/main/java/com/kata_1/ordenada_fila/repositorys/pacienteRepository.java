package com.kata_1.ordenada_fila.repositorys;

import com.kata_1.ordenada_fila.models.PacienteModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface pacienteRepository extends JpaRepository<PacienteModel, UUID>, JpaSpecificationExecutor<PacienteModel> {
    boolean existsByNome(String nome);
}

