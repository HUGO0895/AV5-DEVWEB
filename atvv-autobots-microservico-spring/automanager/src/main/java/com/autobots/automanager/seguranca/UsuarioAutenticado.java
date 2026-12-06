package com.autobots.automanager.seguranca;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.autobots.automanager.entidades.CredencialUsuarioSenha;
import com.autobots.automanager.enumeracoes.PerfilUsuario;

/** Usuario logado: carrega o id do usuario e seus perfis (viram ROLE_<PERFIL>). */
public class UsuarioAutenticado implements UserDetails {
	private static final long serialVersionUID = 1L;

	private final Long usuarioId;
	private final String nomeUsuario;
	private final String senha;
	private final boolean ativo;
	private final Set<PerfilUsuario> perfis;

	public UsuarioAutenticado(CredencialUsuarioSenha credencial) {
		this.usuarioId = credencial.getUsuario().getId();
		this.nomeUsuario = credencial.getNomeUsuario();
		this.senha = credencial.getSenha();
		this.ativo = !credencial.isInativo();
		this.perfis = Set.copyOf(credencial.getUsuario().getPerfis());
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public Set<PerfilUsuario> getPerfis() {
		return perfis;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return perfis.stream().map(p -> new SimpleGrantedAuthority("ROLE_" + p.name())).collect(Collectors.toList());
	}

	@Override
	public String getPassword() {
		return senha;
	}

	@Override
	public String getUsername() {
		return nomeUsuario;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return ativo;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return ativo;
	}
}
