package com.autobots.funcionarios.seguranca;

import java.util.Set;

/** Dados do usuario logado extraidos do token JWT ja validado. */
public class UsuarioToken {
	private final String token;
	private final Long usuarioId;
	private final Set<String> perfis;

	public UsuarioToken(String token, Long usuarioId, Set<String> perfis) {
		this.token = token;
		this.usuarioId = usuarioId;
		this.perfis = perfis;
	}

	public String getToken() {
		return token;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public boolean administrador() {
		return perfis.contains("ADMINISTRADOR");
	}

	public boolean gerente() {
		return perfis.contains("GERENTE");
	}
}
