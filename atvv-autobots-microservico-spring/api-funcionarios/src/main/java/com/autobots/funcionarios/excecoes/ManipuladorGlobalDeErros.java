package com.autobots.funcionarios.excecoes;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.autobots.funcionarios.seguranca.ErroResposta;

@ControllerAdvice
public class ManipuladorGlobalDeErros {

	/** Repassa o status e o corpo de erro do automanager (401, 403, 404...). */
	@ExceptionHandler(ErroRemoto.class)
	public ResponseEntity<?> manipularErroRemoto(ErroRemoto erro) {
		String corpo = erro.getCorpo();
		if (corpo != null && !corpo.trim().isEmpty() && corpo.trim().startsWith("{")) {
			return ResponseEntity.status(erro.getStatus()).contentType(MediaType.APPLICATION_JSON).body(corpo);
		}
		return ResponseEntity.status(erro.getStatus())
				.body(new ErroResposta("Erro no sistema automanager", erro.getStatus().getReasonPhrase()));
	}

	@ExceptionHandler(RequisicaoInvalida.class)
	public ResponseEntity<ErroResposta> manipularRequisicaoInvalida(RequisicaoInvalida erro) {
		return new ResponseEntity<>(new ErroResposta(erro.getTitulo(), erro.getMessage()), HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(AcessoNegado.class)
	public ResponseEntity<ErroResposta> manipularAcessoNegado(AcessoNegado erro) {
		return new ResponseEntity<>(new ErroResposta("Acesso negado", erro.getMessage()), HttpStatus.FORBIDDEN);
	}
}
