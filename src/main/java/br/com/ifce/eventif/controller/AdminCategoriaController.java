package br.com.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.ifce.eventif.dto.CategoriaForm;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.service.CategoriaService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/categorias")
public class AdminCategoriaController {

    private final CategoriaService categoriaService;

    public AdminCategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @ModelAttribute("active")
    String menuAtivo() {
        return "admin-categorias";
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listarComContagem());
        return "admin/categorias-lista";
    }

    @GetMapping("/nova")
    public String nova(Model model) {
        return exibirFormulario(model, new CategoriaForm(), null);
    }

    @PostMapping
    public String criar(
            @Valid @ModelAttribute("form") CategoriaForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(model, form, null);
        }
        try {
            categoriaService.criar(form);
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "categoria.invalida", ex.getMessage());
            return exibirFormulario(model, form, null);
        }
        redirect.addFlashAttribute("mensagem", "Categoria cadastrada com sucesso.");
        return "redirect:/admin/categorias";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return exibirFormulario(model, categoriaService.buscarForm(id), id);
    }

    @PostMapping("/{id}")
    public String atualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") CategoriaForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(model, form, id);
        }
        try {
            categoriaService.atualizar(id, form);
        } catch (CadastroInvalidoException ex) {
            result.rejectValue(ex.getCampo(), "categoria.invalida", ex.getMessage());
            return exibirFormulario(model, form, id);
        }
        redirect.addFlashAttribute("mensagem", "Categoria atualizada.");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            categoriaService.excluir(id);
            redirect.addFlashAttribute("mensagem", "Categoria excluída.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    private String exibirFormulario(Model model, CategoriaForm form, Long categoriaId) {
        model.addAttribute("form", form);
        model.addAttribute("categoriaId", categoriaId);
        return "admin/categoria-form";
    }
}
