package com.autobots.automanager.seguranca;

import javax.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginDTO {
	@NotBlank(message = "nomeUsuario é obrigatorio")
	private String nomeUsuario;
	@NotBlank(message = "senha é obrigatoria")
	private String senha;
}
