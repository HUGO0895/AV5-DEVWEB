package com.autobots.automanager.seguranca;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.autobots.automanager.entidades.CredencialUsuarioSenha;
import com.autobots.automanager.repositorios.CredencialUsuarioSenhaRepositorio;

@Service
public class DetalhesUsuarioServico implements UserDetailsService {
	@Autowired
	private CredencialUsuarioSenhaRepositorio repositorio;

	@Override
	public UserDetails loadUserByUsername(String nomeUsuario) throws UsernameNotFoundException {
		CredencialUsuarioSenha credencial = repositorio.findByNomeUsuario(nomeUsuario)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario não encontrado"));
		if (credencial.getUsuario() == null)
			throw new UsernameNotFoundException("Credencial sem usuario");
		return new UsuarioAutenticado(credencial);
	}
}
