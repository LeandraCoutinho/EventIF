package br.com.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.dto.CadastroUsuarioForm;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("active", "login");
        return "auth/login";
    }

    @GetMapping("/cadastro")
    public String formularioCadastro(Model model) {
        model.addAttribute("active", "cadastro");
        model.addAttribute("form", new CadastroUsuarioForm());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(
            @Valid @ModelAttribute("form") CadastroUsuarioForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("active", "cadastro");
            return "auth/cadastro";
        }
        try {
            usuarioService.cadastrarParticipante(form);
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "cadastro.invalido", ex.getMessage());
            model.addAttribute("active", "cadastro");
            return "auth/cadastro";
        }
        redirect.addFlashAttribute("mensagem", "Conta criada com sucesso! Entre com seu e-mail e senha.");
        return "redirect:/login";
    }
}
