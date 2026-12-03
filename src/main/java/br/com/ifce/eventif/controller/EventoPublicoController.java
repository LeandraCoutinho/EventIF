package br.com.ifce.eventif.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import br.com.ifce.eventif.dto.EventoCardView;
import br.com.ifce.eventif.service.AtividadeService;
import br.com.ifce.eventif.service.CategoriaService;
import br.com.ifce.eventif.service.EventoService;

@Controller
public class EventoPublicoController {

    private static final int TAMANHO_PAGINA = 2;

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final CategoriaService categoriaService;

    public EventoPublicoController(
            EventoService eventoService,
            AtividadeService atividadeService,
            CategoriaService categoriaService) {
        this.eventoService = eventoService;
        this.atividadeService = atividadeService;
        this.categoriaService = categoriaService;
    }

    @GetMapping("/")
    public String index(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        int paginaSegura = Math.max(0, page);
        Page<EventoCardView> pagina = eventoService.listarPublicados(
                categoriaId,
                PageRequest.of(paginaSegura, TAMANHO_PAGINA));

        model.addAttribute("active", "eventos");
        model.addAttribute("pagina", pagina);
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("categoriaId", categoriaId);
        return "eventos/lista";
    }

    @GetMapping("/eventos/{id}")
    public String detalhe(@PathVariable Long id, Authentication authentication, Model model) {
        String emailUsuario = null;
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            emailUsuario = authentication.getName();
        }

        model.addAttribute("active", "eventos");
        model.addAttribute("evento", eventoService.buscarDetalhePublico(id));
        model.addAttribute("atividades", atividadeService.listarDoEventoPublico(id, emailUsuario));
        return "eventos/detalhe";
    }
}
