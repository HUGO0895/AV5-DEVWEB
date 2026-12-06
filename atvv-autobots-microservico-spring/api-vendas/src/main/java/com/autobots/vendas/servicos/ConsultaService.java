package com.autobots.vendas.servicos;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.autobots.vendas.cliente.AutomanagerCliente;
import com.autobots.vendas.excecoes.AcessoNegado;
import com.autobots.vendas.excecoes.RequisicaoInvalida;
import com.autobots.vendas.seguranca.UsuarioToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Serviços e peças vendidos por empresa (loja) em um período. */
@Service
public class ConsultaService {
	@Autowired
	private AutomanagerCliente automanager;

	private final ObjectMapper mapper = new ObjectMapper();

	/** Datas yyyy-MM-dd; {@code fim} inclusivo. */
	public ObjectNode vendasNoPeriodo(UsuarioToken usuario, Long empresaId, String inicioTexto, String fimTexto) {
		LocalDate inicio = lerData("inicio", inicioTexto);
		LocalDate fim = lerData("fim", fimTexto);
		if (fim.isBefore(inicio))
			throw new RequisicaoInvalida("Período inválido", "A data 'fim' não pode ser anterior à data 'inicio'");
		ZoneId zona = ZoneId.systemDefault();
		Instant de = inicio.atStartOfDay(zona).toInstant();
		Instant ate = fim.plusDays(1).atStartOfDay(zona).toInstant(); // exclusivo

		ObjectNode resposta = cabecalho(usuario, empresaId);
		Map<Long, JsonNode> servicos = porId(automanager.obter("/servicos", usuario.getToken()));
		Map<Long, JsonNode> mercadorias = porId(automanager.obter("/mercadorias", usuario.getToken()));

		List<JsonNode> doPeriodo = new ArrayList<>();
		for (JsonNode venda : automanager.obter("/vendas", usuario.getToken())) {
			Instant cadastro = instante(venda.path("cadastro"));
			if (daEmpresa(venda, empresaId) && cadastro != null && !cadastro.isBefore(de) && cadastro.isBefore(ate))
				doPeriodo.add(venda);
		}
		doPeriodo.sort(Comparator.comparing((JsonNode v) -> instante(v.path("cadastro"))));

		ArrayNode vendas = mapper.createArrayNode();
		double totalServicos = 0;
		double totalMercadorias = 0;
		for (JsonNode venda : doPeriodo) {
			ObjectNode saida = venda.deepCopy();
			ArrayNode itensServico = detalhar(venda.path("servicos"), servicos);
			ArrayNode itensMercadoria = detalhar(venda.path("mercadorias"), mercadorias);
			double somaServicos = somarValores(itensServico);
			double somaMercadorias = somarValores(itensMercadoria);
			saida.set("servicos", itensServico);
			saida.set("mercadorias", itensMercadoria);
			saida.put("total", arredondar(somaServicos + somaMercadorias));
			vendas.add(saida);
			totalServicos += somaServicos;
			totalMercadorias += somaMercadorias;
		}
		resposta.put("inicio", inicio.toString());
		resposta.put("fim", fim.toString());
		resposta.put("quantidadeVendas", vendas.size());
		resposta.put("totalServicos", arredondar(totalServicos));
		resposta.put("totalMercadorias", arredondar(totalMercadorias));
		resposta.put("totalGeral", arredondar(totalServicos + totalMercadorias));
		resposta.set("vendas", vendas);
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

	/** Troca uma lista de ids pelos registros completos correspondentes. */
	private ArrayNode detalhar(JsonNode ids, Map<Long, JsonNode> registros) {
		ArrayNode saida = mapper.createArrayNode();
		for (JsonNode id : ids) {
			JsonNode registro = registros.get(id.asLong());
			if (registro != null)
				saida.add(registro);
		}
		return saida;
	}

	private double somarValores(ArrayNode itens) {
		double soma = 0;
		for (JsonNode item : itens)
			soma += item.path("valor").asDouble();
		return soma;
	}

	private double arredondar(double valor) {
		return Math.round(valor * 100.0) / 100.0;
	}

	/** O automanager serializa datas como texto ISO-8601 (ou epoch em milissegundos). */
	private Instant instante(JsonNode data) {
		if (data == null || data.isMissingNode() || data.isNull())
			return null;
		if (data.isNumber())
			return Instant.ofEpochMilli(data.asLong());
		try {
			return OffsetDateTime.parse(data.asText()).toInstant();
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	private LocalDate lerData(String campo, String texto) {
		if (texto == null || texto.trim().isEmpty())
			throw new RequisicaoInvalida("Período inválido",
					"Informe o parâmetro '" + campo + "' no formato yyyy-MM-dd");
		try {
			return LocalDate.parse(texto.trim());
		} catch (DateTimeParseException e) {
			throw new RequisicaoInvalida("Período inválido",
					"O parâmetro '" + campo + "' deve estar no formato yyyy-MM-dd (ex.: 2026-01-31)");
		}
	}
}
