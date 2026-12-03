package br.com.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.service.UsuarioService;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;

    public AdminUsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ModelAttribute("active")
    String menuAtivo() {
        return "admin-usuarios";
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listarParaAdmin());
        return "admin/usuarios-lista";
    }

    @PostMapping("/{id}/organizador/conceder")
    public String concederOrganizador(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            usuarioService.concederOrganizador(id);
            redirect.addFlashAttribute("mensagem", "Perfil de organizador concedido.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/organizador/retirar")
    public String retirarOrganizador(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            usuarioService.retirarOrganizador(id);
            redirect.addFlashAttribute("mensagem", "Perfil de organizador retirado.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
