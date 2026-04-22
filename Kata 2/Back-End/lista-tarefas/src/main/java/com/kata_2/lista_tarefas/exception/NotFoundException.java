package com.kata_2.lista_tarefas.exception;

public class NotFoundException extends RuntimeException{
    // Construtor da classe NotFoundException que retorna uma mensagem personalizada
    public NotFoundException(String message) {
        super(message);
    }
}