package com.autobots.funcionarios.controles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.funcionarios.seguranca.JwtFiltro;
import com.autobots.funcionarios.seguranca.UsuarioToken;
import com.autobots.funcionarios.servicos.ConsultaService;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Micro-serviço "Funcionários". Consulta para uma empresa ({@code /empresas/{id}/funcionarios}) e para todas as empresas
 * que o usuário pode ver ({@code /relatorios/funcionarios}). Acesso: ADMINISTRADOR e GERENTE (só a sua empresa); o
 * filtro JWT já barrou os demais.
 */
@RestController
public class ConsultaControle {
	@Autowired
	private ConsultaService servico;

	@GetMapping("/empresas/{empresaId}/funcionarios")
	public ResponseEntity<JsonNode> funcionarios(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario,
			@PathVariable Long empresaId) {
		return ResponseEntity.ok(servico.funcionarios(usuario, empresaId));
	}

	@GetMapping("/relatorios/funcionarios")
	public ResponseEntity<List<JsonNode>> funcionariosDeTodas(@RequestAttribute(JwtFiltro.ATRIBUTO) UsuarioToken usuario) {
		return ResponseEntity.ok(deTodas(usuario, id -> servico.funcionarios(usuario, id)));
	}

	private List<JsonNode> deTodas(UsuarioToken usuario, Function<Long, JsonNode> consulta) {
		List<JsonNode> resultado = new ArrayList<>();
		for (Long id : servico.empresasDoUsuario(usuario))
			resultado.add(consulta.apply(id));
		return resultado;
	}
}
