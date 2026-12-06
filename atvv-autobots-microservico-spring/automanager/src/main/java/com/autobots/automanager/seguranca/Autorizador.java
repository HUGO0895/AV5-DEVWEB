package com.autobots.automanager.seguranca;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.autobots.automanager.DTO.Request.AtualizarCredencialDTO;
import com.autobots.automanager.DTO.Request.AtualizarUsuarioDTO;
import com.autobots.automanager.DTO.Request.AtualizarVeiculoDTO;
import com.autobots.automanager.DTO.Request.CriarCredencialDTO;
import com.autobots.automanager.DTO.Request.CriarDocumento;
import com.autobots.automanager.DTO.Request.CriarEmailDTO;
import com.autobots.automanager.DTO.Request.CriarEnderecoDTO;
import com.autobots.automanager.DTO.Request.CriarTelefone;
import com.autobots.automanager.DTO.Request.CriarUsuarioDTO;
import com.autobots.automanager.DTO.Request.CriarVeiculoDTO;
import com.autobots.automanager.DTO.Request.CriarVendaDTO;
import com.autobots.automanager.entidades.Credencial;
import com.autobots.automanager.entidades.Documento;
import com.autobots.automanager.entidades.Email;
import com.autobots.automanager.entidades.Endereco;
import com.autobots.automanager.entidades.Telefone;
import com.autobots.automanager.entidades.Usuario;
import com.autobots.automanager.entidades.Veiculo;
import com.autobots.automanager.entidades.Venda;
import com.autobots.automanager.enumeracoes.PerfilUsuario;
import com.autobots.automanager.repositorios.CredencialRepositorio;
import com.autobots.automanager.repositorios.DocumentoRepositorio;
import com.autobots.automanager.repositorios.EmailRepositorio;
import com.autobots.automanager.repositorios.EnderecoRepositorio;
import com.autobots.automanager.repositorios.EmpresaRepositorio;
import com.autobots.automanager.repositorios.TelefoneRepositorio;
import com.autobots.automanager.repositorios.UsuarioRepositorio;
import com.autobots.automanager.repositorios.VeiculoRepositorio;
import com.autobots.automanager.repositorios.VendaRepositorio;

/**
 * Regras de autorizacao por perfil (Tabela 1 do enunciado). Usada em @PreAuthorize ("@autz.metodo(...)")
 * e para filtrar listagens nos controllers.
 *
 * <pre>
 * ADMINISTRADOR: tudo, inclusive criar/remover administradores.
 * GERENTE:       CRUD de usuarios GERENTE/VENDEDOR/CLIENTE (nunca ADMINISTRADOR); CRUD de servicos, vendas e mercadorias.
 * VENDEDOR:      CRUD de usuarios CLIENTE; le servicos e mercadorias; cria vendas feitas por si e le as suas.
 * CLIENTE:       le o proprio cadastro; le as vendas em que foi consumidor.
 * </pre>
 *
 * Dados que pertencem a um usuario (telefones, documentos, e-mails, endereco, credenciais, veiculos) seguem a regra
 * do usuario dono. Empresas: somente ADMINISTRADOR. Quando o registro nao existe, a checagem libera para que a
 * requisicao termine em 404 normalmente.
 */
@Component("autz")
public class Autorizador {
	@Autowired
	private UsuarioRepositorio usuarioRepo;
	@Autowired
	private EmpresaRepositorio empresaRepo;
	@Autowired
	private TelefoneRepositorio telefoneRepo;
	@Autowired
	private DocumentoRepositorio documentoRepo;
	@Autowired
	private EmailRepositorio emailRepo;
	@Autowired
	private EnderecoRepositorio enderecoRepo;
	@Autowired
	private CredencialRepositorio credencialRepo;
	@Autowired
	private VeiculoRepositorio veiculoRepo;
	@Autowired
	private VendaRepositorio vendaRepo;

	// ------------------------------------------------------------------ quem esta logado

	private UsuarioAutenticado atual() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado)
			return (UsuarioAutenticado) auth.getPrincipal();
		return null;
	}

	private boolean tem(PerfilUsuario perfil) {
		UsuarioAutenticado u = atual();
		return u != null && u.getPerfis().contains(perfil);
	}

	private boolean souEu(Usuario usuario) {
		UsuarioAutenticado u = atual();
		return u != null && usuario != null && u.getUsuarioId().equals(usuario.getId());
	}

	private boolean souEuId(Long id) {
		UsuarioAutenticado u = atual();
		return u != null && id != null && u.getUsuarioId().equals(id);
	}

	public boolean admin() {
		return tem(PerfilUsuario.ADMINISTRADOR);
	}

	public boolean gerente() {
		return tem(PerfilUsuario.GERENTE);
	}

	// ------------------------------------------------------------------ usuarios

	/** Pode o usuario logado criar/alterar/excluir um usuario que tenha estes perfis? */
	public boolean gerenciaPerfis(Set<PerfilUsuario> alvo) {
		if (alvo == null)
			return false;
		if (admin())
			return true;
		if (gerente() && !alvo.contains(PerfilUsuario.ADMINISTRADOR))
			return true;
		return tem(PerfilUsuario.VENDEDOR) && !alvo.isEmpty()
				&& alvo.stream().allMatch(p -> p == PerfilUsuario.CLIENTE);
	}

	public boolean gerenciaUsuario(Usuario alvo) {
		return alvo != null && gerenciaPerfis(alvo.getPerfis());
	}

	public boolean leUsuario(Usuario alvo) {
		return alvo != null && (gerenciaUsuario(alvo) || souEu(alvo));
	}

	public boolean gerenciaUsuarioId(Long id) {
		return porId(id, usuarioRepo::findById, this::gerenciaUsuario);
	}

	public boolean leUsuarioId(Long id) {
		return porId(id, usuarioRepo::findById, this::leUsuario);
	}

	public boolean criarUsuario(CriarUsuarioDTO dto) {
		return gerenciaPerfis(dto.getPerfis());
	}

	public boolean atualizarUsuario(AtualizarUsuarioDTO dto) {
		return gerenciaUsuarioId(dto.getId()) && (dto.getPerfis() == null || gerenciaPerfis(dto.getPerfis()));
	}

	// ------------------------------------------------------------------ dados que pertencem a um usuario

	private boolean gerenciaDono(Usuario dono) {
		return dono == null ? admin() : gerenciaUsuario(dono);
	}

	private boolean leDono(Usuario dono) {
		return dono == null ? admin() : leUsuario(dono);
	}

	/** Para DTOs de criacao: usuario dono e/ou empresa dona (empresa so o administrador). */
	private boolean gerenciaDono(Long usuarioId, Long empresaId) {
		if (empresaId != null && !admin())
			return false;
		if (usuarioId != null)
			return gerenciaUsuarioId(usuarioId);
		return admin();
	}

	// telefones
	public boolean leTelefone(Telefone t) {
		return t != null && leDono(t.getUsuario());
	}

	public boolean gerenciaTelefone(Telefone t) {
		return t != null && gerenciaDono(t.getUsuario());
	}

	public boolean leTelefoneId(Long id) {
		return porId(id, telefoneRepo::findById, this::leTelefone);
	}

	public boolean gerenciaTelefoneId(Long id) {
		return porId(id, telefoneRepo::findById, this::gerenciaTelefone);
	}

	public boolean criarTelefone(CriarTelefone dto) {
		return gerenciaDono(dto.getUsuarioId(), dto.getEmpresaId());
	}

	// documentos
	public boolean leDocumento(Documento d) {
		return d != null && leDono(d.getUsuario());
	}

	public boolean gerenciaDocumento(Documento d) {
		return d != null && gerenciaDono(d.getUsuario());
	}

	public boolean leDocumentoId(Long id) {
		return porId(id, documentoRepo::findById, this::leDocumento);
	}

	public boolean gerenciaDocumentoId(Long id) {
		return porId(id, documentoRepo::findById, this::gerenciaDocumento);
	}

	public boolean criarDocumento(CriarDocumento dto) {
		return gerenciaDono(dto.getUsuarioId(), null);
	}

	// e-mails
	public boolean leEmail(Email e) {
		return e != null && leDono(e.getUsuario());
	}

	public boolean gerenciaEmail(Email e) {
		return e != null && gerenciaDono(e.getUsuario());
	}

	public boolean criarEmail(CriarEmailDTO dto) {
		return gerenciaDono(dto.getUsuarioId(), null);
	}

	public boolean leEmailId(Long id) {
		return porId(id, emailRepo::findById, this::leEmail);
	}

	public boolean gerenciaEmailId(Long id) {
		return porId(id, emailRepo::findById, this::gerenciaEmail);
	}

	// enderecos (pertencem a um usuario ou a uma empresa; de empresa so o administrador)
	private Usuario donoDoEndereco(Endereco e) {
		return usuarioRepo.findByEnderecoId(e.getId()).orElse(null);
	}

	public boolean leEndereco(Endereco e) {
		return e != null && leDono(donoDoEndereco(e));
	}

	public boolean gerenciaEndereco(Endereco e) {
		return e != null && gerenciaDono(donoDoEndereco(e));
	}

	public boolean leEnderecoId(Long id) {
		return porId(id, enderecoRepo::findById, this::leEndereco);
	}

	public boolean gerenciaEnderecoId(Long id) {
		return porId(id, enderecoRepo::findById, this::gerenciaEndereco);
	}

	public boolean criarEndereco(CriarEnderecoDTO dto) {
		return gerenciaDono(dto.getUsuarioId(), dto.getEmpresaId());
	}

	// credenciais
	public boolean leCredencial(Credencial c) {
		return c != null && leDono(c.getUsuario());
	}

	public boolean gerenciaCredencial(Credencial c) {
		return c != null && gerenciaDono(c.getUsuario());
	}

	public boolean leCredencialId(Long id) {
		return porId(id, credencialRepo::findById, this::leCredencial);
	}

	public boolean gerenciaCredencialId(Long id) {
		return porId(id, credencialRepo::findById, this::gerenciaCredencial);
	}

	public boolean criarCredencial(CriarCredencialDTO dto) {
		return gerenciaDono(dto.getUsuarioId(), null);
	}

	public boolean atualizarCredencial(AtualizarCredencialDTO dto) {
		return gerenciaCredencialId(dto.getId());
	}

	// veiculos (dono = proprietario)
	public boolean leVeiculo(Veiculo v) {
		return v != null && leDono(v.getProprietario());
	}

	public boolean gerenciaVeiculo(Veiculo v) {
		return v != null && gerenciaDono(v.getProprietario());
	}

	public boolean leVeiculoId(Long id) {
		return porId(id, veiculoRepo::findById, this::leVeiculo);
	}

	public boolean gerenciaVeiculoId(Long id) {
		return porId(id, veiculoRepo::findById, this::gerenciaVeiculo);
	}

	public boolean criarVeiculo(CriarVeiculoDTO dto) {
		return gerenciaDono(dto.getProprietarioId(), null);
	}

	public boolean atualizarVeiculo(AtualizarVeiculoDTO dto) {
		return gerenciaVeiculoId(dto.getId())
				&& (dto.getProprietarioId() == null || gerenciaUsuarioId(dto.getProprietarioId()));
	}

	// ------------------------------------------------------------------ vendas

	public boolean leVenda(Venda v) {
		if (v == null)
			return false;
		if (admin() || gerente())
			return true;
		if (tem(PerfilUsuario.VENDEDOR) && souEu(v.getFuncionario()))
			return true;
		return tem(PerfilUsuario.CLIENTE) && souEu(v.getCliente());
	}

	public boolean leVendaId(Long id) {
		return porId(id, vendaRepo::findById, this::leVenda);
	}

	/** Administrador e gerente criam qualquer venda; vendedor somente vendas feitas por ele mesmo. */
	public boolean criarVenda(CriarVendaDTO dto) {
		if (admin() || gerente())
			return true;
		return tem(PerfilUsuario.VENDEDOR) && souEuId(dto.getFuncionarioId());
	}

	// ------------------------------------------------------------------ util

	private <T> boolean porId(Long id, Function<Long, Optional<T>> busca, Function<T, Boolean> regra) {
		if (id == null)
			return false;
		Optional<T> achado = busca.apply(id);
		return achado.map(regra).orElse(true);
	}
}
