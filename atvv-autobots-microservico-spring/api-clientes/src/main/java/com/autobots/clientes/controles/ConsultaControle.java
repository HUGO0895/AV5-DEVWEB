package com.autobots.clientes.controles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.clientes.seguranca.JwtFiltro;
import com.autobots.clientes.seguranca.UsuarioToken;
import com.autobots.clientes.servicos.ConsultaService;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Micro-serviço "Clientes". Consulta para uma empresa ({@code /empresas/{id}/clientes}) e para todas as empresas
 * que o usuário pode ver ({@code /relatorios/clientes}). Acesso: ADMINISTRADOR e GERENTE (só a sua empresa); o
 * filtro JWT já barrou os demais.
 */
@RestController
public class ConsultaControle {
	@Autowired
	private ConsultaService servico;

	@GetMapping("/empresas/{empresaId}/clientes")
	public ResponseEntity<JsonNode> clientes(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario,
			@PathVariable Long empresaId) {
		return ResponseEntity.ok(servico.clientes(usuario, empresaId));
	}

	@GetMapping("/relatorios/clientes")
	public ResponseEntity<List<JsonNode>> clientesDeTodas(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario) {
		return ResponseEntity.ok(deTodas(usuario, id -> servico.clientes(usuario, id)));
	}

	private List<JsonNode> deTodas(UsuarioToken usuario, Function<Long, JsonNode> consulta) {
		List<JsonNode> resultado = new ArrayList<>();
		for (Long id : servico.empresasDoUsuario(usuario))
			resultado.add(consulta.apply(id));
		return resultado;
	}
}
