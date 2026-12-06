package com.autobots.automanager.seguranca;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.autobots.automanager.DTO.Response.ErroRespostaDTO;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Respostas JSON (mesmo formato dos demais erros da API) para 401 e 403 geradas pelos filtros. */
@Component
public class RespostasSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {
	private final ObjectMapper mapper = new ObjectMapper();

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
			throws IOException {
		escrever(response, HttpStatus.UNAUTHORIZED, "Não autenticado", "Informe um token JWT válido no header Authorization (Bearer)");
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
			throws IOException {
		escrever(response, HttpStatus.FORBIDDEN, "Acesso negado", "Seu perfil não tem permissão para esta operação");
	}

	private void escrever(HttpServletResponse response, HttpStatus status, String titulo, String mensagem) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(mapper.writeValueAsString(new ErroRespostaDTO(titulo, mensagem)));
	}
}
