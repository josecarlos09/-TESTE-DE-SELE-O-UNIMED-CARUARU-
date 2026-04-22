package com.kata_1.ordenada_fila.services.impl;

import com.kata_1.ordenada_fila.dtos.PacienteRecordDto;
import com.kata_1.ordenada_fila.enums.NivelUrgencia;
import com.kata_1.ordenada_fila.exceptions.NotFoundException;
import com.kata_1.ordenada_fila.models.PacienteModel;
import com.kata_1.ordenada_fila.repositorys.pacienteRepository;
import com.kata_1.ordenada_fila.services.PacienteService;

import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PacienteServiceImpl implements PacienteService {

    final pacienteRepository repository;

    public PacienteServiceImpl(pacienteRepository repository) {
        this.repository = repository;
    }

    /**
     * Busca um paciente pelo ID informado.
     *
     * Este método realiza a consulta no repositório e valida a existência do paciente.
     * Caso não exista um registro correspondente ao ID fornecido, uma exceção é lançada.
     *
     * Regra de negócio:
     * - Não é permitido retornar um resultado vazio; a ausência do paciente é tratada
     *   como erro de domínio e resulta em exceção.
     *
     * @param pacienteId identificador único do paciente
     * @return Optional contendo o paciente encontrado
     * @throws NotFoundException caso não exista paciente com o ID informado
     */
    @Override
    public Optional<PacienteModel> findById(UUID pacienteId) {
        Optional<PacienteModel> pacienteOptional = repository.findById(pacienteId);

        // Valida a existência do paciente
        if (pacienteOptional.isEmpty()) {
            throw new NotFoundException("ERRO: PACIENTE NÃO ENCONTRADO!");
        }
        return pacienteOptional;
    }

    /**
     * Realiza o cadastro de um novo paciente.
     *
     * Este método é responsável por:
     * 1. Converter os dados recebidos via DTO para a entidade PacienteModel.
     * 2. Definir automaticamente o horário de chegada do paciente com base no fuso horário local.
     * 3. Calcular a urgência efetiva a partir da urgência original e da idade do paciente, aplicando as regras de negócio estabelecidas.
     * 4. Persistir o paciente no banco de dados.
     *
     * Regras de negócio aplicadas:
     * - O horário de chegada é gerado no momento do cadastro.
     * - A urgência efetiva é derivada da urgência original, podendo ser ajustada conforme:
     *   • Idade ≥ 60 anos com urgência MÉDIA → promovido para ALTA
     *   • Idade < 18 anos → aumento de +1 nível de urgência
     *
     * @param dto objeto contendo os dados de entrada para cadastro do paciente
     * @return entidade PacienteModel persistida no banco de dados
     */
    @Override
    public PacienteModel savePaciente(PacienteRecordDto dto) {
        // Instancia o PacienteModel e realiza a conversão dos dados do DTO para a entidade
        var pacienteModel = new PacienteModel();
        BeanUtils.copyProperties(dto, pacienteModel);

        // Define horário de chegada
        pacienteModel.setHorarioChegada(LocalTime.now(ZoneId.of("America/Recife")));

        // Calcula urgência efetiva
        NivelUrgencia urgenciaCalculada = calcularUrgenciaEfetiva(dto.urgenciaOriginal(), dto.dataNasc());

        pacienteModel.setUrgenciaEfetiva(urgenciaCalculada);
        return repository.save(pacienteModel);
    }

    /**
     * Atualiza os dados de um paciente existente.
     *
     * Este método é responsável por:
     * 1. Atualizar os dados da entidade PacienteModel com base nas informações do DTO.
     * 2. Recalcular a urgência efetiva, garantindo que as regras de negócio sejam reaplicadas
     *    sempre que houver alteração nos dados relevantes (ex: data de nascimento ou urgência original).
     * 3. Persistir as alterações no banco de dados.
     *
     * Regras de negócio aplicadas:
     * - A urgência efetiva é recalculada a partir da urgência original e da idade do paciente.
     * - Idade ≥ 60 anos com urgência MÉDIA → promovido para ALTA.
     * - Idade < 18 anos → aumento de +1 nível de urgência.
     *
     * Observação:
     * - O horário de chegada não deve ser alterado durante a atualização, pois representa
     *   o momento original de entrada na fila.
     *
     * @param pacienteModel entidade já existente no banco de dados
     * @param dto objeto contendo os novos dados para atualização
     * @return entidade PacienteModel atualizada e persistida
     */
    @Override
    public PacienteModel updatePaciente(PacienteModel pacienteModel, PacienteRecordDto dto) {
        // conversão dos dados do DTO para a entidade
        BeanUtils.copyProperties(dto, pacienteModel);

        // Recalcula urgência ao atualizar
        NivelUrgencia urgenciaCalculada = calcularUrgenciaEfetiva(dto.urgenciaOriginal(), dto.dataNasc());

        pacienteModel.setUrgenciaEfetiva(urgenciaCalculada);
        return repository.save(pacienteModel);
    }

    /**
     * Remove um paciente do sistema.
     *
     * Este método realiza a exclusão do registro do paciente no banco de dados
     * com base na entidade informada.
     *
     * Regras de negócio:
     * - A entidade deve existir previamente no banco de dados.
     * - A exclusão é definitiva (delete físico), removendo o registro de forma permanente.
     *
     * Observação:
     * - O método retorna a entidade removida apenas para fins de confirmação ou uso posterior,
     *   embora não seja uma prática obrigatória em operações de deleção.
     *
     * @param pacienteModel entidade do paciente a ser removida
     * @return entidade PacienteModel que foi excluída
     */
    @Override
    public PacienteModel deletePaciente(PacienteModel pacienteModel) {
        repository.delete(pacienteModel);
        return pacienteModel;
    }

    /**
     * Lista os pacientes com suporte a paginação.
     *
     *
     * Funcionalidades:
     * - Paginação dos resultados para melhor performance e controle de grandes volumes de dados.
     * - Suporte a ordenação conforme definido no Pageable.
     *
     * Regras de negócio:
     * - A paginação deve sempre ser respeitada para evitar sobrecarga de dados.
     *
     * @param pageable objeto que define paginação (página, tamanho, ordenação)
     * @return página contendo os pacientes encontrados conforme os critérios informados
     */
    @Override
    public Page<PacienteModel> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    /**
     * Método responsável por aplicar a regra principal de ordenação da fila de pacientes.
     *
     * A ordenação segue dois critérios:
     * 1. Prioridade pela urgência efetiva (maior peso primeiro → casos mais graves vêm antes)
     * 2. Em caso de empate, ordena pelo horário de chegada (ordem crescente → quem chegou primeiro tem prioridade)
     *
     * Essa lógica garante que pacientes mais urgentes sejam atendidos primeiro,
     * respeitando também a ordem de chegada para casos com o mesmo nível de urgência.
     *
     * Trata-se do ponto central do desafio, pois implementa a regra de negócio
     * responsável pela organização correta da fila de atendimento.
     */
    @Override
    public List<PacienteModel> findAllOrdenado() {

        return repository.findAll()
                .stream()
                .sorted(Comparator
                        .comparing((PacienteModel p) -> p.getUrgenciaEfetiva().getPeso())
                        .reversed()
                        .thenComparing(PacienteModel::getHorarioChegada)
                )
                .toList();
    }


    /**
     * Calcula a urgência efetiva do paciente com base nas regras de negócio.
     *
     * A urgência efetiva não é apenas o valor original informado, mas sim
     * um nível ajustado dinamicamente conforme a idade do paciente.
     *
     * Regras aplicadas:
     * 1. Pacientes idosos (≥ 60 anos) com urgência MÉDIA são promovidos para ALTA.
     * 2. Pacientes menores de 18 anos têm sua urgência aumentada em um nível.
     *
     * As regras podem ser cumulativas. Exemplo:
     * - Um paciente menor de idade já com urgência ALTA pode ser promovido
     *   para um nível superior (caso exista, como CRÍTICA).
     *
     * @param original  nível de urgência informado inicialmente
     * @param dataNasc  data de nascimento do paciente (utilizada para cálculo da idade)
     * @return nível de urgência ajustado conforme as regras de negócio
     */
    private NivelUrgencia calcularUrgenciaEfetiva(NivelUrgencia original, LocalDate dataNasc) {

        int idade = Period.between(dataNasc, LocalDate.now()).getYears();

        NivelUrgencia ajustada = original;

        // Regra 4: Idoso (60+) com MÉDIA → ALTA
        if (idade >= 60 && original == NivelUrgencia.MEDIA) {
            ajustada = NivelUrgencia.ALTA;
        }

        // Regra 5: Menor de 18 → sobe +1 nível
        if (idade < 18) {
            ajustada = ajustada.subir();
        }

        return ajustada;
    }

    /**
     * Verifica a existência do registro do paciente pelo nome informado.
     */
    @Override
    public boolean existsByNome(String nome) {
        return repository.existsByNome(nome);
    }
}