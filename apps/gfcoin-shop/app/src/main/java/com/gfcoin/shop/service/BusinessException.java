package com.gfcoin.shop.service;

/** Erro de regra de negócio (saldo insuficiente, produto esgotado, dados inválidos...). */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
