package com.autobots.automanager.seguranca;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

/** Gera e valida tokens JWT (HS256). */
@Component
public class JwtServico {
	private final SecretKey chave;
	private final long expiracaoMs;

	public JwtServico(@Value("${jwt.secret}") String segredo, @Value("${jwt.expiracao-ms}") long expiracaoMs) {
		if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32)
			throw new IllegalStateException("jwt.secret precisa ter ao menos 32 caracteres");
		this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
		this.expiracaoMs = expiracaoMs;
	}

	public long getExpiracaoMs() {
		return expiracaoMs;
	}

	public String gerar(UsuarioAutenticado usuario) {
		Date agora = new Date();
		List<String> perfis = usuario.getPerfis().stream().map(Enum::name).sorted().collect(Collectors.toList());
		return Jwts.builder()
				.setSubject(usuario.getUsername())
				.claim("uid", usuario.getUsuarioId())
				.claim("perfis", perfis)
				.setIssuedAt(agora)
				.setExpiration(new Date(agora.getTime() + expiracaoMs))
				.signWith(chave, SignatureAlgorithm.HS256)
				.compact();
	}

	/** Retorna o nome de usuario (subject) se o token for valido e nao expirado; senao null. */
	public String validarEExtrairUsuario(String token) {
		try {
			Claims claims = Jwts.parserBuilder().setSigningKey(chave).build().parseClaimsJws(token).getBody();
			return claims.getSubject();
		} catch (JwtException | IllegalArgumentException e) {
			return null;
		}
	}
}
