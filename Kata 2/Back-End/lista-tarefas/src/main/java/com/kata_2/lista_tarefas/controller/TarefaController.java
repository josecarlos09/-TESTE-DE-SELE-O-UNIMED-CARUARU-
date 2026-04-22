package com.kata_2.lista_tarefas.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.kata_2.lista_tarefas.dto.TarefaRecordDTO;
import com.kata_2.lista_tarefas.model.TarefaModel;
import com.kata_2.lista_tarefas.service.TarefaService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/tarefa")
public class TarefaController {

    // Logger utilizado para rastreamento e depuração das operações da API
    Logger logger = LogManager.getLogger(TarefaController.class);

    // Serviço responsável pelas regras de negócio da entidade Tarefa
    final TarefaService tarefaService;

    public TarefaController(TarefaService tarefaService) {
        this.tarefaService = tarefaService;
    }

    /**
     * Endpoint responsável por registrar uma nova tarefa.
     *
     * Regras:
     * - Não permite títulos duplicados
     * - Registra log da operação
     * - Retorna status 201 (Created) em sucesso
     */
    @PostMapping("/registro")
    public ResponseEntity<Object> registroTarefa(@RequestBody TarefaRecordDTO tarefaRecordDTO) {

        // Verifica se já existe uma tarefa com o mesmo título
        if (tarefaService.existByTitulo(tarefaRecordDTO.titulo())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("ERRO, TAREFA JÁ EXISTENTE!");
        }

        // Log da requisição de criação
        logger.debug("POST: Registro da tarefa {}", tarefaRecordDTO);
        // Persiste a tarefa no banco de dados
        return ResponseEntity.status(HttpStatus.CREATED).body(tarefaService.registrarTarefa(tarefaRecordDTO));
    }

    /**
     * Endpoint responsável por listar todas as tarefas com paginação.
     *
     * Adiciona HATEOAS para navegação entre recursos.
     */
    @GetMapping
    public ResponseEntity<Page<TarefaModel>> getAllTarefas(Pageable pageable) {

        Page<TarefaModel> tarefaModelPageSpec = tarefaService.findAll(pageable);
        // Adiciona link HATEOAS para cada tarefa individual
        if (!tarefaModelPageSpec.isEmpty()) {
            tarefaModelPageSpec.forEach(tarefa ->
                    tarefa.add(linkTo(methodOn(TarefaController.class)
                            .getOnTarefa(tarefa.getTarefaId()))
                            .withSelfRel()));
        }
        return ResponseEntity.ok(tarefaModelPageSpec);
    }

    /**
     * Endpoint responsável por buscar uma tarefa pelo ID.
     *
     * @param tarefaId identificador único da tarefa
     * @return tarefa encontrada ou exceção caso não exista
     */
    @GetMapping("/{tarefaId}")
    public ResponseEntity<Object> getOnTarefa(@PathVariable(value = "tarefaId") UUID tarefaId) {

        logger.debug("GET: getOnTarefa, consulta: {}", tarefaId);
        return ResponseEntity.status(HttpStatus.OK).body(tarefaService.findById(tarefaId));
    }

    /**
     * Endpoint responsável por deletar uma tarefa pelo ID.
     *
     * @param tarefaId identificador da tarefa a ser removida
     */
    @DeleteMapping("/{tarefaId}")
    public ResponseEntity<Object> deleteTarefa(@PathVariable(value = "tarefaId") UUID tarefaId) {

        // Busca e remove a tarefa
        tarefaService.deleteTarefa(tarefaService.findById(tarefaId).get());
        logger.debug("DELETE: deleteTarefa, tarefaId recebido: {}", tarefaId);
        return ResponseEntity.status(HttpStatus.OK).body("Tarefa deletada com sucesso!");
    }

    /**
     * Endpoint responsável por atualizar uma tarefa existente.
     *
     * Utiliza JsonView para controle de campos permitidos na atualização.
     *
     * @param tarefaId identificador da tarefa
     * @param tarefaRecordDTO dados atualizados da tarefa
     */
    @PutMapping("/{tarefaId}")
    public ResponseEntity<Object> updateTarefa(@PathVariable(value = "tarefaId") UUID tarefaId, @RequestBody
                                               @Validated(TarefaRecordDTO.TarefaView.AtualizarTarefa.class)
                                               @JsonView(TarefaRecordDTO.TarefaView.AtualizarTarefa.class)
                                               TarefaRecordDTO tarefaRecordDTO) {

        logger.debug("PUT: updateTarefa, tarefaId recebido: {}", tarefaId);
        return ResponseEntity.status(HttpStatus.OK).body(tarefaService.updateTarefa(tarefaService.findById(tarefaId).get(), tarefaRecordDTO));
    }
}