package br.com.ifce.eventif.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.EventoCardView;
import br.com.ifce.eventif.dto.EventoForm;
import br.com.ifce.eventif.dto.EventoOrganizadorView;
import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Categoria;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.AcessoNegadoRecursoException;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.EventoRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    public EventoService(
            EventoRepository eventoRepository,
            AtividadeRepository atividadeRepository,
            InscricaoRepository inscricaoRepository,
            CategoriaService categoriaService,
            UsuarioService usuarioService) {
        this.eventoRepository = eventoRepository;
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
    }

    /** RF09 + RT02: Listagem pública paginada de eventos PUBLICADOS com filtro opcional por categoria. */
    @Transactional(readOnly = true)
    public Page<EventoCardView> listarPublicados(Long categoriaId, Pageable pageable) {
        Page<Evento> pagina = (categoriaId != null)
                ? eventoRepository.findByStatusAndCategoriaIdOrderByDataInicioAsc(StatusEvento.PUBLICADO, categoriaId, pageable)
                : eventoRepository.findByStatusOrderByDataInicioAsc(StatusEvento.PUBLICADO, pageable);

        return pagina.map(this::toCardView);
    }

    /** RF10: Detalhe público do evento (não expõe rascunhos). */
    @Transactional(readOnly = true)
    public EventoCardView buscarDetalhePublico(Long eventoId) {
        Evento evento = eventoRepository.findWithDetalhesById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
        if (evento.getStatus() == StatusEvento.RASCUNHO) {
            throw new RecursoNaoEncontradoException("Este evento ainda não foi publicado.");
        }
        return toCardView(evento);
    }

    @Transactional(readOnly = true)
    public List<EventoOrganizadorView> listarDoOrganizador(String emailOrganizador) {
        Usuario organizador = usuarioService.buscarPorEmail(emailOrganizador);
        return eventoRepository.findByOrganizadorIdOrderByDataInicioDesc(organizador.getId()).stream()
                .map(e -> new EventoOrganizadorView(
                        e.getId(),
                        e.getTitulo(),
                        e.getCategoria().getNome(),
                        e.getLocal(),
                        e.getDataInicio(),
                        e.getDataFim(),
                        e.getStatus(),
                        atividadeRepository.countByEventoId(e.getId())))
                .toList();
    }

    /** RS05: Garante que o evento pertence ao organizador autenticado (403 caso contrário). */
    @Transactional(readOnly = true)
    public Evento buscarEventoDoOrganizador(Long eventoId, String emailOrganizador) {
        Usuario organizador = usuarioService.buscarPorEmail(emailOrganizador);
        Evento evento = eventoRepository.findWithDetalhesById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
        if (!evento.getOrganizador().getId().equals(organizador.getId())) {
            throw new AcessoNegadoRecursoException("Você não tem permissão para gerenciar eventos de outro organizador.");
        }
        return evento;
    }

    @Transactional(readOnly = true)
    public EventoForm buscarFormDoOrganizador(Long eventoId, String emailOrganizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, emailOrganizador);
        EventoForm form = new EventoForm();
        form.setTitulo(evento.getTitulo());
        form.setDescricao(evento.getDescricao());
        form.setLocal(evento.getLocal());
        form.setCategoriaId(evento.getCategoria().getId());
        form.setDataInicio(evento.getDataInicio());
        form.setDataFim(evento.getDataFim());
        return form;
    }

    /** RF05 + RN02: Todo evento nasce em RASCUNHO e com dataFim >= dataInicio. */
    @Transactional
    public Evento criar(EventoForm form, String emailOrganizador) {
        validarPeriodoEvento(form);
        Usuario organizador = usuarioService.buscarPorEmail(emailOrganizador);
        Categoria categoria = categoriaService.buscarPorId(form.getCategoriaId());

        Evento evento = new Evento(
                form.getTitulo().trim(),
                form.getDescricao().trim(),
                form.getLocal().trim(),
                form.getDataInicio(),
                form.getDataFim(),
                StatusEvento.RASCUNHO,
                categoria,
                organizador);
        return eventoRepository.save(evento);
    }

    /** RF05 + RN02 + RS05: Atualiza evento próprio validando período e atividades existentes. */
    @Transactional
    public void atualizar(Long eventoId, EventoForm form, String emailOrganizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, emailOrganizador);
        validarPeriodoEvento(form);

        List<Atividade> atividades = atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
        for (Atividade atv : atividades) {
            if (atv.getInicio().toLocalDate().isBefore(form.getDataInicio())
                    || atv.getFim().toLocalDate().isAfter(form.getDataFim())) {
                throw new CadastroInvalidoException(
                        "dataInicio",
                        "Existe atividade cadastrada fora deste período (" + atv.getTitulo() + "). Ajuste as atividades antes de alterar as datas do evento.");
            }
        }

        Categoria categoria = categoriaService.buscarPorId(form.getCategoriaId());
        evento.setTitulo(form.getTitulo().trim());
        evento.setDescricao(form.getDescricao().trim());
        evento.setLocal(form.getLocal().trim());
        evento.setCategoria(categoria);
        evento.setDataInicio(form.getDataInicio());
        evento.setDataFim(form.getDataFim());
        eventoRepository.save(evento);
    }

    /** RF06 + RS05: Publica evento próprio em estado RASCUNHO. */
    @Transactional
    public void publicar(Long eventoId, String emailOrganizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, emailOrganizador);
        if (evento.getStatus() != StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Apenas eventos em rascunho podem ser publicados.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
        eventoRepository.save(evento);
    }

    /** RF06 + RS05: Encerra evento próprio em estado PUBLICADO. */
    @Transactional
    public void encerrar(Long eventoId, String emailOrganizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, emailOrganizador);
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Apenas eventos publicados podem ser encerrados.");
        }
        evento.setStatus(StatusEvento.ENCERRADO);
        eventoRepository.save(evento);
    }

    /** RF05 + RS05: Exclui evento próprio se ainda não houver inscrições associadas. */
    @Transactional
    public void excluir(Long eventoId, String emailOrganizador) {
        Evento evento = buscarEventoDoOrganizador(eventoId, emailOrganizador);
        if (inscricaoRepository.existsByAtividadeEventoId(eventoId)) {
            throw new RegraNegocioException("Não é possível excluir este evento porque já existem participantes inscritos em suas atividades.");
        }
        eventoRepository.delete(evento);
    }

    private static void validarPeriodoEvento(EventoForm form) {
        if (form.getDataFim().isBefore(form.getDataInicio())) {
            throw new CadastroInvalidoException(
                    "dataFim",
                    "A data de término deve ser igual ou posterior à data de início do evento.");
        }
    }

    private EventoCardView toCardView(Evento e) {
        return new EventoCardView(
                e.getId(),
                e.getTitulo(),
                e.getDescricao(),
                e.getLocal(),
                e.getDataInicio(),
                e.getDataFim(),
                e.getStatus(),
                e.getCategoria().getNome(),
                e.getOrganizador().getNome(),
                atividadeRepository.countByEventoId(e.getId()));
    }
}
