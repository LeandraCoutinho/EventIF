package br.com.ifce.eventif.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.service.CertificadoPdfService;
import br.com.ifce.eventif.service.CertificadoService;
import br.com.ifce.eventif.service.InscricaoService;

@Controller
public class ParticipanteController {

    private final InscricaoService inscricaoService;
    private final CertificadoService certificadoService;
    private final CertificadoPdfService certificadoPdfService;

    public ParticipanteController(
            InscricaoService inscricaoService,
            CertificadoService certificadoService,
            CertificadoPdfService certificadoPdfService) {
        this.inscricaoService = inscricaoService;
        this.certificadoService = certificadoService;
        this.certificadoPdfService = certificadoPdfService;
    }

    @GetMapping("/minhas-inscricoes")
    public String minhasInscricoes(Authentication auth, Model model) {
        model.addAttribute("active", "minhas-inscricoes");
        model.addAttribute("grupos", inscricaoService.listarMinhasInscricoes(auth.getName()));
        return "participante/inscricoes";
    }

    @PostMapping("/inscricoes/atividade/{atividadeId}")
    public String inscrever(
            @PathVariable Long atividadeId,
            @RequestParam(required = false) Long eventoId,
            Authentication auth,
            RedirectAttributes redirect) {
        try {
            Long idEvento = inscricaoService.inscrever(atividadeId, auth.getName());
            redirect.addFlashAttribute("mensagem", "Inscrição realizada com sucesso!");
            return "redirect:/eventos/" + idEvento;
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            return eventoId != null ? "redirect:/eventos/" + eventoId : "redirect:/";
        }
    }

    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(
            @PathVariable Long id,
            Authentication auth,
            RedirectAttributes redirect) {
        try {
            inscricaoService.cancelar(id, auth.getName());
            redirect.addFlashAttribute("mensagem", "Inscrição cancelada.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/minhas-inscricoes";
    }

    @GetMapping("/certificados/{eventoId}")
    public String certificado(
            @PathVariable Long eventoId,
            Authentication auth,
            Model model,
            RedirectAttributes redirect) {
        try {
            model.addAttribute("active", "minhas-inscricoes");
            model.addAttribute("certificado", certificadoService.gerarCertificado(eventoId, auth.getName()));
            return "participante/certificado";
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/minhas-inscricoes";
        }
    }

    @GetMapping("/certificados/{eventoId}/pdf")
    public ResponseEntity<byte[]> certificadoPdf(@PathVariable Long eventoId, Authentication auth) {
        try {
            byte[] pdf = certificadoPdfService.gerarPdf(eventoId, auth.getName());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename("certificado-evento-" + eventoId + ".pdf")
                    .build());
            return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
        } catch (RegraNegocioException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(ex.getMessage().getBytes(StandardCharsets.UTF_8));
        }
    }
}
