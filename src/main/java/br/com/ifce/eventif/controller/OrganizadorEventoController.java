package br.com.ifce.eventif.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.dto.EventoForm;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.service.CategoriaService;
import br.com.ifce.eventif.service.EventoService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;

    public OrganizadorEventoController(EventoService eventoService, CategoriaService categoriaService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
    }

    @ModelAttribute("active")
    String menuAtivo() {
        return "organizador";
    }

    @GetMapping
    public String listar(Authentication auth, Model model) {
        model.addAttribute("eventos", eventoService.listarDoOrganizador(auth.getName()));
        return "organizador/eventos-lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        return exibirFormulario(model, new EventoForm(), null);
    }

    @PostMapping
    public String criar(
            @Valid @ModelAttribute("form") EventoForm form,
            BindingResult result,
            Authentication auth,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(model, form, null);
        }
        try {
            eventoService.criar(form, auth.getName());
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "evento.invalido", ex.getMessage());
            return exibirFormulario(model, form, null);
        }
        redirect.addFlashAttribute("mensagem", "Evento criado em rascunho. Adicione atividades e publique quando estiver pronto.");
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Authentication auth, Model model) {
        EventoForm form = eventoService.buscarFormDoOrganizador(id, auth.getName());
        return exibirFormulario(model, form, id);
    }

    @PostMapping("/{id}")
    public String atualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") EventoForm form,
            BindingResult result,
            Authentication auth,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(model, form, id);
        }
        try {
            eventoService.atualizar(id, form, auth.getName());
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "evento.invalido", ex.getMessage());
            return exibirFormulario(model, form, id);
        }
        redirect.addFlashAttribute("mensagem", "Evento atualizado com sucesso.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            eventoService.publicar(id, auth.getName());
            redirect.addFlashAttribute("mensagem", "Evento publicado no portal.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/encerrar")
    public String encerrar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            eventoService.encerrar(id, auth.getName());
            redirect.addFlashAttribute("mensagem", "Evento encerrado. Certificados liberados para participantes com presença.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            eventoService.excluir(id, auth.getName());
            redirect.addFlashAttribute("mensagem", "Evento excluído.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    private String exibirFormulario(Model model, EventoForm form, Long eventoId) {
        model.addAttribute("form", form);
        model.addAttribute("eventoId", eventoId);
        model.addAttribute("categorias", categoriaService.listarTodas());
        return "organizador/evento-form";
    }
}
