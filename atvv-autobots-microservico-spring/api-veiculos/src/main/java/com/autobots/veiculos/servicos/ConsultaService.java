package com.autobots.veiculos.servicos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.autobots.veiculos.cliente.AutomanagerCliente;
import com.autobots.veiculos.excecoes.AcessoNegado;
import com.autobots.veiculos.seguranca.UsuarioToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Veículos atendidos por empresa (loja): os que constam em alguma venda da empresa. */
@Service
public class ConsultaService {
	@Autowired
	private AutomanagerCliente automanager;

	private final ObjectMapper mapper = new ObjectMapper();

	/** Veiculos que constam em alguma venda da empresa. */
	public ObjectNode veiculosAtendidos(UsuarioToken usuario, Long empresaId) {
		ObjectNode resposta = cabecalho(usuario, empresaId);
		Set<Long> ids = new TreeSet<>();
		for (JsonNode venda : automanager.obter("/vendas", usuario.getToken())) {
			if (daEmpresa(venda, empresaId) && venda.path("veiculo").isNumber())
				ids.add(venda.path("veiculo").asLong());
		}
		Map<Long, JsonNode> veiculos = porId(automanager.obter("/veiculos", usuario.getToken()));
		ArrayNode atendidos = mapper.createArrayNode();
		for (Long id : ids) {
			JsonNode veiculo = veiculos.get(id);
			if (veiculo != null)
				atendidos.add(veiculo);
		}
		resposta.put("quantidade", atendidos.size());
		resposta.set("veiculos", atendidos);
		return resposta;
	}
	/** ADMINISTRADOR consulta qualquer empresa; GERENTE somente a empresa a que pertence. */
	private void validarAcesso(UsuarioToken usuario, Long empresaId) {
		if (usuario.administrador())
			return;
		Long minhaEmpresa = empresaDoUsuario(usuario);
		if (minhaEmpresa == null || !minhaEmpresa.equals(empresaId))
			throw new AcessoNegado("O gerente só pode consultar a própria empresa");
	}

	private Long empresaDoUsuario(UsuarioToken usuario) {
		JsonNode eu = automanager.obter("/usuarios/" + usuario.getUsuarioId(), usuario.getToken());
		JsonNode empresa = eu.path("empresa");
		return empresa.isNumber() ? empresa.asLong() : null;
	}

	/** Ids das empresas que o usuario pode consultar. */
	public List<Long> empresasDoUsuario(UsuarioToken usuario) {
		List<Long> ids = new ArrayList<>();
		if (usuario.administrador()) {
			automanager.obter("/empresas", usuario.getToken()).forEach(e -> ids.add(e.path("id").asLong()));
			ids.sort(Comparator.naturalOrder());
		} else {
			Long minha = empresaDoUsuario(usuario);
			if (minha != null)
				ids.add(minha);
		}
		return ids;
	}

	/** Cabecalho de cada resposta. Razao social e nome fantasia vem de /empresas, que so o administrador le. */
	private ObjectNode cabecalho(UsuarioToken usuario, Long empresaId) {
		validarAcesso(usuario, empresaId);
		ObjectNode resposta = mapper.createObjectNode();
		resposta.put("empresaId", empresaId);
		if (usuario.administrador()) {
			JsonNode empresa = automanager.obter("/empresas/" + empresaId, usuario.getToken());
			resposta.set("razaoSocial", empresa.path("razaoSocial"));
			resposta.set("nomeFantasia", empresa.path("nomeFantasia"));
		}
		return resposta;
	}

	private boolean daEmpresa(JsonNode item, Long empresaId) {
		return item.path("empresa").isNumber() && item.path("empresa").asLong() == empresaId;
	}

	private ArrayNode filtrar(JsonNode lista, Predicate<JsonNode> regra) {
		ArrayNode saida = mapper.createArrayNode();
		for (JsonNode item : lista)
			if (regra.test(item))
				saida.add(item);
		return saida;
	}

	private Map<Long, JsonNode> porId(JsonNode lista) {
		Map<Long, JsonNode> mapa = new HashMap<>();
		for (JsonNode item : lista)
			mapa.put(item.path("id").asLong(), item);
		return mapa;
	}
}
