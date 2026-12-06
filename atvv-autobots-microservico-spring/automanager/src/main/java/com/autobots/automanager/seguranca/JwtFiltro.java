package com.autobots.automanager.seguranca;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Le o header "Authorization: Bearer <token>", valida o JWT e autentica a requisicao. */
@Component
public class JwtFiltro extends OncePerRequestFilter {
	@Autowired
	private JwtServico jwtServico;
	@Autowired
	private DetalhesUsuarioServico detalhesUsuarioServico;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String cabecalho = request.getHeader("Authorization");
		if (cabecalho != null && cabecalho.startsWith("Bearer ")
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			String nomeUsuario = jwtServico.validarEExtrairUsuario(cabecalho.substring(7).trim());
			if (nomeUsuario != null) {
				try {
					// recarrega do banco: perfis alterados ou credencial inativada valem imediatamente
					UserDetails usuario = detalhesUsuarioServico.loadUserByUsername(nomeUsuario);
					if (usuario.isEnabled()) {
						UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(usuario, null,
								usuario.getAuthorities());
						auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
						SecurityContextHolder.getContext().setAuthentication(auth);
					}
				} catch (UsernameNotFoundException e) {
					// token de usuario que nao existe mais: segue sem autenticar (401)
				}
			}
		}
		chain.doFilter(request, response);
	}
}
