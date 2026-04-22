package com.kata_2.lista_tarefas.service.impl;

import com.kata_2.lista_tarefas.dto.TarefaRecordDTO;
import com.kata_2.lista_tarefas.enums.StatusTarefa;
import com.kata_2.lista_tarefas.exception.NotFoundException;
import com.kata_2.lista_tarefas.model.TarefaModel;
import com.kata_2.lista_tarefas.repository.TarefaRepository;
import com.kata_2.lista_tarefas.service.TarefaService;

import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementação da camada de serviço responsável por encapsular
 * as regras de negócio relacionadas à entidade Tarefa.
 *
 * Esta classe atua como intermediária entre o Controller e o Repository,
 * garantindo validações, regras de negócio e consistência dos dados.
 */
@Service
public class TarefaServiceImpl implements TarefaService {

    /**
     * Repositório responsável pelas operações de persistência da entidade Tarefa.
     */
    final TarefaRepository tarefaRepository;

    public TarefaServiceImpl(TarefaRepository tarefaRepository) {
        this.tarefaRepository = tarefaRepository;
    }

    /**
     * Busca uma tarefa pelo seu ID.
     *
     * @param tarefaId identificador único da tarefa
     * @return Optional contendo a tarefa encontrada
     * @throws NotFoundException caso a tarefa não exista
     */
    @Override
    public Optional<TarefaModel> findById(UUID tarefaId) {

        Optional<TarefaModel> tarefaOptional = tarefaRepository.findById(tarefaId);

        if (tarefaOptional.isEmpty()) {
            throw new NotFoundException("ERRO: TAREFA NÃO ENCONTRADA!");
        }

        return tarefaOptional;
    }

    /**
     * Retorna todas as tarefas de forma paginada.
     *
     * @param pageable configuração de paginação
     * @return página de tarefas
     */
    @Override
    public Page<TarefaModel> findAll(Pageable pageable) {
        return tarefaRepository.findAll(pageable);
    }

    /**
     * Registra uma nova tarefa no sistema.
     *
     * Regras aplicadas:
     * - Status inicial sempre definido como PENDENTE
     * - Datas de criação e atualização são registradas automaticamente
     *
     * @param tarefaRecordDTO dados da tarefa recebidos da requisição
     * @return tarefa persistida no banco de dados
     */
    @Override
    public TarefaModel registrarTarefa(TarefaRecordDTO tarefaRecordDTO) {

        var tarefaModel = new TarefaModel();

        // Copia propriedades básicas do DTO para a entidade
        BeanUtils.copyProperties(tarefaRecordDTO, tarefaModel);

        tarefaModel.setTitulo(tarefaRecordDTO.titulo());
        tarefaModel.setStatus(StatusTarefa.PENDENTE);
        tarefaModel.setDataCadastroTarefa(LocalDateTime.now(ZoneId.of("America/Recife")));
        tarefaModel.setDataAtualizacaoTarefa(LocalDateTime.now(ZoneId.of("America/Recife")));

        return tarefaRepository.save(tarefaModel);
    }

    /**
     * Atualiza uma tarefa existente.
     *
     * Regras aplicadas:
     * - Atualiza título e status
     * - Atualiza automaticamente a data de modificação
     *
     * @param tarefaModel entidade já existente no banco
     * @param tarefaRecordDTO dados novos enviados pelo cliente
     * @return tarefa atualizada
     */
    @Transactional
    @Override
    public TarefaModel updateTarefa(TarefaModel tarefaModel, TarefaRecordDTO tarefaRecordDTO) {

        tarefaModel.setStatus(tarefaRecordDTO.status());
        tarefaModel.setTitulo(tarefaRecordDTO.titulo());
        tarefaModel.setDataAtualizacaoTarefa(LocalDateTime.now(ZoneId.of("America/Recife")));

        tarefaRepository.save(tarefaModel);

        return tarefaModel;
    }

    /**
     * Remove uma tarefa do sistema.
     *
     * @param tarefaModel entidade a ser removida
     * @return entidade removida
     */
    @Override
    public TarefaModel deleteTarefa(TarefaModel tarefaModel) {
        tarefaRepository.delete(tarefaModel);
        return tarefaModel;
    }

    /**
     * Verifica se já existe uma tarefa com o mesmo título.
     *
     * @param titulo título da tarefa
     * @return true se existir, false caso contrário
     */
    @Override
    public boolean existByTitulo(String titulo) {
        return tarefaRepository.existsByTitulo(titulo);
    }
}