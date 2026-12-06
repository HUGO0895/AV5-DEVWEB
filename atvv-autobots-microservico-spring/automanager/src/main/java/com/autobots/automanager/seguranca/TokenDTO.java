package com.autobots.automanager.seguranca;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TokenDTO {
	private String token;
	private String tipo;
	private long expiraEmMs;
	private Long usuarioId;
	private List<String> perfis;
}
