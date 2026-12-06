package com.autobots.funcionarios.excecoes;

import org.springframework.http.HttpStatus;

/** Erro devolvido pelo automanager (ou falha ao falar com ele), repassado ao cliente da API. */
public class ErroRemoto extends RuntimeException {
	private static final long serialVersionUID = 1L;
	private final HttpStatus status;
	private final String corpo;

	public ErroRemoto(HttpStatus status, String corpo) {
		super(status.toString());
		this.status = status;
		this.corpo = corpo;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public String getCorpo() {
		return corpo;
	}
}
