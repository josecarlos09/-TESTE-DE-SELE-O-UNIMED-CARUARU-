package com.kata_1.ordenada_fila.enums;

public enum NivelUrgencia {
    BAIXA(1),
    MEDIA(2),
    ALTA(3),
    CRITICA(4);

    private final int peso;

    NivelUrgencia(int peso) {
        this.peso = peso;
    }

    public int getPeso() { return peso; }

    public NivelUrgencia subir() {
        return switch (this) {
            case BAIXA -> MEDIA;
            case MEDIA -> ALTA;
            case ALTA -> CRITICA;
            case CRITICA -> CRITICA; // teto — não estoura
        };
    }
}