package com.autobots.vendas.controles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.vendas.seguranca.JwtFiltro;
import com.autobots.vendas.seguranca.UsuarioToken;
import com.autobots.vendas.servicos.ConsultaService;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Micro-serviço "Vendas por período". Consulta para uma empresa ({@code /empresas/{id}/vendas}) e para todas as empresas
 * que o usuário pode ver ({@code /relatorios/vendas}). Acesso: ADMINISTRADOR e GERENTE (só a sua empresa); o
 * filtro JWT já barrou os demais.
 */
@RestController
public class ConsultaControle {
	@Autowired
	private ConsultaService servico;

	@GetMapping("/empresas/{empresaId}/vendas")
	public ResponseEntity<JsonNode> vendas(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario,
			@PathVariable Long empresaId, @RequestParam(required = false) String inicio,
			@RequestParam(required = false) String fim) {
		return ResponseEntity.ok(servico.vendasNoPeriodo(usuario, empresaId, inicio, fim));
	}

	@GetMapping("/relatorios/vendas")
	public ResponseEntity<List<JsonNode>> vendasDeTodas(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario,
			@RequestParam(required = false) String inicio, @RequestParam(required = false) String fim) {
		return ResponseEntity.ok(deTodas(usuario, id -> servico.vendasNoPeriodo(usuario, id, inicio, fim)));
	}

	private List<JsonNode> deTodas(UsuarioToken usuario, Function<Long, JsonNode> consulta) {
		List<JsonNode> resultado = new ArrayList<>();
		for (Long id : servico.empresasDoUsuario(usuario))
			resultado.add(consulta.apply(id));
		return resultado;
	}
}
