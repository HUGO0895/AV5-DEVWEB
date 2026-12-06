package com.autobots.automanager.seguranca;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.automanager.entidades.CredencialUsuarioSenha;
import com.autobots.automanager.repositorios.CredencialUsuarioSenhaRepositorio;

/** Autenticacao: troca nomeUsuario + senha por um token JWT. */
@RestController
public class AutenticacaoControle {
	@Autowired
	private CredencialUsuarioSenhaRepositorio repositorio;
	@Autowired
	private PasswordEncoder encoder;
	@Autowired
	private JwtServico jwtServico;

	@PostMapping("/login")
	@Transactional
	public ResponseEntity<TokenDTO> login(@RequestBody @Valid LoginDTO dto) {
		CredencialUsuarioSenha credencial = repositorio.findByNomeUsuario(dto.getNomeUsuario())
				.orElseThrow(() -> new BadCredentialsException("Usuário ou senha inválidos"));
		if (credencial.isInativo() || credencial.getUsuario() == null
				|| !encoder.matches(dto.getSenha(), credencial.getSenha()))
			throw new BadCredentialsException("Usuário ou senha inválidos");

		credencial.setUltimoAcesso(new Date());
		repositorio.save(credencial);

		UsuarioAutenticado usuario = new UsuarioAutenticado(credencial);
		List<String> perfis = usuario.getPerfis().stream().map(Enum::name).sorted().collect(Collectors.toList());
		return ResponseEntity.ok(new TokenDTO(jwtServico.gerar(usuario), "Bearer", jwtServico.getExpiracaoMs(),
				usuario.getUsuarioId(), perfis));
	}
}
