package br.com.ifce.eventif.config;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.ModelAndView;

import br.com.ifce.eventif.exception.AcessoNegadoRecursoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.repository.UsuarioRepository;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final UsuarioRepository usuarioRepository;

    public GlobalControllerAdvice(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @ModelAttribute("usuarioLogadoNome")
    public String usuarioLogadoNome(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return usuarioRepository.findByEmail(authentication.getName())
                .map(u -> u.getNome())
                .orElse(authentication.getName());
    }

    @ExceptionHandler(AcessoNegadoRecursoException.class)
    public ModelAndView tratarAcessoNegado(AcessoNegadoRecursoException ex) {
        ModelAndView mav = new ModelAndView("error/403");
        mav.setStatus(HttpStatus.FORBIDDEN);
        mav.addObject("mensagemErro", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ModelAndView tratarNaoEncontrado(RecursoNaoEncontradoException ex) {
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("mensagemErro", ex.getMessage());
        return mav;
    }
}
