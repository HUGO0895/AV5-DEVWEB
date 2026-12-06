package com.autobots.funcionarios.seguranca;

/** Mesmo formato de erro do automanager. */
public class ErroResposta {
	private final String titulo;
	private final String message;

	public ErroResposta(String titulo, String message) {
		this.titulo = titulo;
		this.message = message;
	}

	public String getTitulo() {
		return titulo;
	}

	public String getMessage() {
		return message;
	}
}
