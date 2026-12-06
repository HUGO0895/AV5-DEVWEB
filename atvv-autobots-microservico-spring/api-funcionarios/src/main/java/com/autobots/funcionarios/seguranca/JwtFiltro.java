package com.autobots.funcionarios.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.crypto.SecretKey;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Protege todas as rotas: exige token JWT valido (o mesmo emitido pelo automanager em POST /login) e perfil
 * ADMINISTRADOR ou GERENTE. O token valido vira o atributo "usuario" da requisicao.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {
	public static final String ATRIBUTO = "usuario";

	private final SecretKey chave;
	private final ObjectMapper mapper = new ObjectMapper();

	public JwtFiltro(@Value("${jwt.secret}") String segredo) {
		if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32)
			throw new IllegalStateException("jwt.secret precisa ter ao menos 32 caracteres");
		this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String cabecalho = request.getHeader("Authorization");
		if (cabecalho == null || !cabecalho.startsWith("Bearer ")) {
			erro(response, HttpStatus.UNAUTHORIZED, "Não autenticado",
					"Informe um token JWT válido no header Authorization (Bearer)");
			return;
		}
		String token = cabecalho.substring(7).trim();
		UsuarioToken usuario;
		try {
			Claims claims = Jwts.parserBuilder().setSigningKey(chave).build().parseClaimsJws(token).getBody();
			Number uid = claims.get("uid", Number.class);
			List<?> lista = claims.get("perfis", List.class);
			Set<String> perfis = new HashSet<>();
			if (lista != null)
				lista.forEach(p -> perfis.add(String.valueOf(p)));
			usuario = new UsuarioToken(token, uid == null ? null : uid.longValue(), perfis);
		} catch (JwtException | IllegalArgumentException e) {
			erro(response, HttpStatus.UNAUTHORIZED, "Não autenticado",
					"Informe um token JWT válido no header Authorization (Bearer)");
			return;
		}
		if (!usuario.administrador() && !usuario.gerente()) {
			erro(response, HttpStatus.FORBIDDEN, "Acesso negado", "Seu perfil não tem permissão para esta operação");
			return;
		}
		request.setAttribute(ATRIBUTO, usuario);
		chain.doFilter(request, response);
	}

	private void erro(HttpServletResponse response, HttpStatus status, String titulo, String mensagem)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(mapper.writeValueAsString(new ErroResposta(titulo, mensagem)));
	}
}
