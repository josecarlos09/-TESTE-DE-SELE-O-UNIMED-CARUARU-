package com.kata_1.ordenada_fila.controllers;

import com.fasterxml.jackson.annotation.JsonView;
import com.kata_1.ordenada_fila.dtos.PacienteRecordDto;
import com.kata_1.ordenada_fila.models.PacienteModel;
import com.kata_1.ordenada_fila.services.PacienteService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/paciente")
public class PacienteController {

    Logger logger = LogManager.getLogger(PacienteController.class);

    final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    /**
     * Endpoint para obter todos os pacientes com paginação e filtragem via Specification.
     * Também adiciona links HATEOAS para cada usuário listado.
     */
    @GetMapping
    public ResponseEntity<Page<PacienteModel>> getAllPacientes(Pageable pageable) {

        Page<PacienteModel> pacienteModelPage = pacienteService.findAll(pageable);
        // Verifica se a lista não está vazia antes de adicionar os links HATEOAS
        if (!pacienteModelPage.isEmpty()) {
            for (PacienteModel paciente : pacienteModelPage.toList()) {
                paciente.add(linkTo(methodOn(PacienteController.class).getOnePaciente(paciente.getPacienteId())).withSelfRel());
            }
        }
        return ResponseEntity.status(HttpStatus.OK).body(pacienteModelPage);
    }

    /**
     * Endpoint para Listar pacientes ordenados por prioridade (CRÍTICA > ALTA > MÉDIA > BAIXA + FIFO)
     */
    @GetMapping("/fila-prioridade")
    public ResponseEntity<List<PacienteModel>> getFilaPrioridade() {

        logger.debug("GET: Listando fila ordenada por prioridade");
        return ResponseEntity.status(HttpStatus.OK).body(pacienteService.findAllOrdenado());
    }

    /**
     * Endpoint para buscar paciente por ID.
     */
    @GetMapping("/{pacienteId}")
    public ResponseEntity<Object> getOnePaciente(@PathVariable(value = "pacienteId") UUID pacienteId) {

        logger.debug("GET: Buscar paciente por ID: {}", pacienteId);
        return ResponseEntity.status(HttpStatus.OK).body(pacienteService.findById(pacienteId));
    }

    /**
     * Endpoint para cadastrar novo paciente.
     */
    @PostMapping
    public ResponseEntity<Object> savePaciente(@RequestBody @Validated(PacienteRecordDto.PacienteView.RegistroPaciente.class)
                                               @JsonView(PacienteRecordDto.PacienteView.RegistroPaciente.class)
                                               PacienteRecordDto pacienteRecordDto) {

        // Regra de negócio: evitar duplicidade de paciente
        if (pacienteService.existsByNome(pacienteRecordDto.nome())) {
            logger.warn("POST: Paciente já existe: {}", pacienteRecordDto.nome());
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Paciente já cadastrado!");
        }

        logger.debug("POST: Criando paciente: {}", pacienteRecordDto.nome());
        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteService.savePaciente(pacienteRecordDto));
    }

    /**
     * Endpoint para atualizar dados do paciente.
     */
    @PutMapping("/{pacienteId}")
    public ResponseEntity<Object> updatePaciente(@PathVariable(value = "pacienteId") UUID pacienteId, @RequestBody
                                                 @Validated(PacienteRecordDto.PacienteView.AtualizarPaciente.class)
                                                 @JsonView(PacienteRecordDto.PacienteView.AtualizarPaciente.class)
                                                 PacienteRecordDto pacienteRecordDto) {

        logger.debug("PUT: Atualizando paciente ID: {}", pacienteId);
        return ResponseEntity.status(HttpStatus.OK).body(pacienteService.updatePaciente(pacienteService.findById(pacienteId).get(), pacienteRecordDto));
    }

    /**
     * Endpoint para deletar registro de paciente.
     */
    @DeleteMapping("/{pacienteId}")
    public ResponseEntity<Object> deletePaciente(@PathVariable(value = "pacienteId") UUID pacienteId) {

        logger.debug("DELETE: Removendo paciente ID: {}", pacienteId);
        pacienteService.deletePaciente(pacienteService.findById(pacienteId).get());
        return ResponseEntity.status(HttpStatus.OK).body("Paciente deletado com sucesso!");
    }
}