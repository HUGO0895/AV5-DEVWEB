package com.autobots.funcionarios.excecoes;

public class RequisicaoInvalida extends RuntimeException {
	private static final long serialVersionUID = 1L;
	private final String titulo;

	public RequisicaoInvalida(String titulo, String mensagem) {
		super(mensagem);
		this.titulo = titulo;
	}

	public String getTitulo() {
		return titulo;
	}
}
