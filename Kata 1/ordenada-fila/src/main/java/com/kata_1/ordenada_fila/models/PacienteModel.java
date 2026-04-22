package com.kata_1.ordenada_fila.models;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.kata_1.ordenada_fila.enums.NivelUrgencia;
import jakarta.persistence.*;
import org.springframework.hateoas.RepresentationModel;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL) // Iclua apenas valores que não sejam nulos.
@Entity
@Table(name = "TB_PACIENTE")
public class PacienteModel extends RepresentationModel<PacienteModel> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO) //
    private UUID pacienteId;

    @Column(nullable = false, unique = true, length = 150)
    private String nome;

    @Column(name = "data_nascimento")
    private LocalDate dataNasc;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private NivelUrgencia urgenciaOriginal;

    @Column(name = "horario_chegada")
    private LocalTime horarioChegada;

    @Column(name = "urgencia_efetiva")
    private NivelUrgencia urgenciaEfetiva;

    // getters e setters
    public UUID getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(UUID pacienteId) {
        this.pacienteId = pacienteId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public LocalDate getDataNasc() {
        return dataNasc;
    }

    public void setDataNasc(LocalDate dataNasc) {
        this.dataNasc = dataNasc;
    }

    public NivelUrgencia getUrgenciaOriginal() {
        return urgenciaOriginal;
    }

    public void setUrgenciaOriginal(NivelUrgencia urgenciaOriginal) {
        this.urgenciaOriginal = urgenciaOriginal;
    }

    public LocalTime getHorarioChegada() {
        return horarioChegada;
    }

    public void setHorarioChegada(LocalTime horarioChegada) {
        this.horarioChegada = horarioChegada;
    }

    public NivelUrgencia getUrgenciaEfetiva() {
        return urgenciaEfetiva;
    }

    public void setUrgenciaEfetiva(NivelUrgencia urgenciaEfetiva) {
        this.urgenciaEfetiva = urgenciaEfetiva;
    }
}
