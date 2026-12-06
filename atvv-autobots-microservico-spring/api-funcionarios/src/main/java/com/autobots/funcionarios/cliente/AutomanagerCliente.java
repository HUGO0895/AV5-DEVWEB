package com.autobots.funcionarios.cliente;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.autobots.funcionarios.excecoes.ErroRemoto;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Comunicacao com o automanager por HTTP. O token do usuario e repassado, entao quem decide o que ele pode ler
 * continua sendo o automanager.
 */
@Component
public class AutomanagerCliente {
	private final RestTemplate rest = new RestTemplate();

	@Value("${automanager.url}")
	private String url;

	public JsonNode obter(String caminho, String token) {
		HttpHeaders cabecalhos = new HttpHeaders();
		cabecalhos.setBearerAuth(token);
		cabecalhos.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
		try {
			JsonNode corpo = rest.exchange(url + caminho, HttpMethod.GET, new HttpEntity<>(cabecalhos), JsonNode.class)
					.getBody();
			return corpo;
		} catch (HttpStatusCodeException e) {
			throw new ErroRemoto(e.getStatusCode(), e.getResponseBodyAsString());
		} catch (ResourceAccessException e) {
			throw new ErroRemoto(HttpStatus.BAD_GATEWAY,
					"{\"titulo\":\"Sistema indisponível\",\"message\":\"Não foi possível acessar o automanager em "
							+ url + "\"}");
		}
	}
}
