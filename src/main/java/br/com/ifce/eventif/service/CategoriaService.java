package br.com.ifce.eventif.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.CategoriaForm;
import br.com.ifce.eventif.dto.CategoriaResumoView;
import br.com.ifce.eventif.entity.Categoria;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.CategoriaRepository;
import br.com.ifce.eventif.repository.EventoRepository;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, EventoRepository eventoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public List<CategoriaResumoView> listarComContagem() {
        return categoriaRepository.findAllByOrderByNomeAsc().stream()
                .map(c -> new CategoriaResumoView(c.getId(), c.getNome(), eventoRepository.countByCategoriaId(c.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    @Transactional(readOnly = true)
    public CategoriaForm buscarForm(Long id) {
        return new CategoriaForm(buscarPorId(id).getNome());
    }

    @Transactional
    public Categoria criar(CategoriaForm form) {
        String nome = form.getNome().trim();
        if (categoriaRepository.existsByNomeIgnoreCase(nome)) {
            throw new CadastroInvalidoException("nome", "Já existe uma categoria com este nome.");
        }
        return categoriaRepository.save(new Categoria(nome));
    }

    @Transactional
    public void atualizar(Long id, CategoriaForm form) {
        Categoria categoria = buscarPorId(id);
        String nome = form.getNome().trim();
        if (categoriaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new CadastroInvalidoException("nome", "Já existe outra categoria com este nome.");
        }
        categoria.setNome(nome);
        categoriaRepository.save(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarPorId(id);
        if (eventoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Não é possível excluir esta categoria porque existem eventos vinculados a ela.");
        }
        categoriaRepository.delete(categoria);
    }
}
