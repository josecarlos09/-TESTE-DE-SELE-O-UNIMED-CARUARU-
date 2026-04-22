package com.kata_1.ordenada_fila.document;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Classe de configuração da documentação da API utilizando SpringDoc OpenAPI.
 *
 * Esta configuração define as informações gerais da API responsável pelo
 * gerenciamento da fila de atendimento de pacientes em uma clínica médica,
 * incluindo regras de priorização baseadas em urgência e critérios adicionais.
 */
@Configuration
public class SpringDoc {

    /**
     * Configuração personalizada do OpenAPI.
     *
     * @return instância de OpenAPI contendo os metadados da API
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Gerenciamento de Fila de Atendimento - Clínica Médica")
                        .description("""
                            Esta API RESTful tem como objetivo gerenciar a fila de atendimento
                            de pacientes em uma clínica médica, garantindo a correta priorização
                            com base em regras de negócio bem definidas.

                            Regras de ordenação da fila:
                            1. Pacientes com urgência CRÍTICA possuem prioridade máxima.
                            2. Pacientes com urgência ALTA têm prioridade sobre MÉDIA e BAIXA.
                            3. Em casos de mesma urgência, o atendimento segue a ordem de chegada (FIFO).
                            4. Pacientes idosos (≥ 60 anos) com urgência MÉDIA são promovidos para ALTA.
                            5. Pacientes menores de 18 anos recebem aumento de +1 nível de prioridade.

                            A API permite:
                            - Cadastro de pacientes
                            - Atualização de dados
                            - Remoção de registros
                            - Consulta com filtros dinâmicos
                            - Ordenação inteligente da fila de atendimento
                        """.stripIndent())
                        .contact(new Contact()
                                .name("Time Backend")
                                .email("backend@clinica.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("http://clinica.com/api/licenca")));
    }
}