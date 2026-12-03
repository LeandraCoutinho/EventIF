package br.com.ifce.eventif.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.dto.AtividadeForm;
import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.TipoAtividade;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.service.AtividadeService;
import br.com.ifce.eventif.service.EventoService;
import br.com.ifce.eventif.service.InscricaoService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organizador/eventos/{eventoId}/atividades")
public class OrganizadorAtividadeController {

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final InscricaoService inscricaoService;

    public OrganizadorAtividadeController(
            EventoService eventoService,
            AtividadeService atividadeService,
            InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.atividadeService = atividadeService;
        this.inscricaoService = inscricaoService;
    }

    @ModelAttribute("active")
    String menuAtivo() {
        return "organizador";
    }

    @GetMapping
    public String listar(@PathVariable Long eventoId, Authentication auth, Model model) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, auth.getName());
        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividadeService.listarDoEventoOrganizador(eventoId, auth.getName()));
        return "organizador/atividades-lista";
    }

    @GetMapping("/nova")
    public String nova(@PathVariable Long eventoId, Authentication auth, Model model) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, auth.getName());
        return exibirFormulario(model, evento, new AtividadeForm(), null);
    }

    @PostMapping
    public String criar(
            @PathVariable Long eventoId,
            @Valid @ModelAttribute("form") AtividadeForm form,
            BindingResult result,
            Authentication auth,
            Model model,
            RedirectAttributes redirect) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, auth.getName());
        if (result.hasErrors()) {
            return exibirFormulario(model, evento, form, null);
        }
        try {
            atividadeService.criar(eventoId, form, auth.getName());
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "atividade.invalida", ex.getMessage());
            return exibirFormulario(model, evento, form, null);
        }
        redirect.addFlashAttribute("mensagem", "Atividade cadastrada com sucesso.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/{atividadeId}/editar")
    public String editar(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            Authentication auth,
            Model model) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, auth.getName());
        AtividadeForm form = atividadeService.buscarForm(eventoId, atividadeId, auth.getName());
        return exibirFormulario(model, evento, form, atividadeId);
    }

    @PostMapping("/{atividadeId}")
    public String atualizar(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            @Valid @ModelAttribute("form") AtividadeForm form,
            BindingResult result,
            Authentication auth,
            Model model,
            RedirectAttributes redirect) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, auth.getName());
        if (result.hasErrors()) {
            return exibirFormulario(model, evento, form, atividadeId);
        }
        try {
            atividadeService.atualizar(eventoId, atividadeId, form, auth.getName());
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "atividade.invalida", ex.getMessage());
            return exibirFormulario(model, evento, form, atividadeId);
        }
        redirect.addFlashAttribute("mensagem", "Atividade atualizada com sucesso.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @PostMapping("/{atividadeId}/excluir")
    public String excluir(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            Authentication auth,
            RedirectAttributes redirect) {
        try {
            atividadeService.excluir(eventoId, atividadeId, auth.getName());
            redirect.addFlashAttribute("mensagem", "Atividade excluída.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/{atividadeId}/presenca")
    public String telaPresenca(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            Authentication auth,
            Model model) {
        Atividade atividade = atividadeService.buscarAtividadeDoOrganizador(eventoId, atividadeId, auth.getName());
        model.addAttribute("evento", atividade.getEvento());
        model.addAttribute("atividade", atividade);
        model.addAttribute("inscritos", inscricaoService.listarInscritosParaPresenca(eventoId, atividadeId, auth.getName()));
        model.addAttribute("podeRegistrarPresenca", inscricaoService.podeRegistrarPresenca(atividade));
        return "organizador/presenca";
    }

    @PostMapping("/{atividadeId}/presenca")
    public String registrarPresenca(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            @RequestParam(name = "presentesIds", required = false) List<Long> presentesIds,
            Authentication auth,
            RedirectAttributes redirect) {
        try {
            inscricaoService.registrarPresenca(eventoId, atividadeId, presentesIds, auth.getName());
            redirect.addFlashAttribute("mensagem", "Lista de presença salva com sucesso.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades/" + atividadeId + "/presenca";
    }

    private String exibirFormulario(Model model, Evento evento, AtividadeForm form, Long atividadeId) {
        model.addAttribute("evento", evento);
        model.addAttribute("form", form);
        model.addAttribute("atividadeId", atividadeId);
        model.addAttribute("tipos", TipoAtividade.values());
        return "organizador/atividade-form";
    }
}
