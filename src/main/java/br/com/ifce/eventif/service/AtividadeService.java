package br.com.ifce.eventif.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.AtividadeDetalheView;
import br.com.ifce.eventif.dto.AtividadeForm;
import br.com.ifce.eventif.dto.AtividadeOrganizadorView;
import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.Inscricao;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final EventoService eventoService;
    private final UsuarioService usuarioService;

    public AtividadeService(
            AtividadeRepository atividadeRepository,
            InscricaoRepository inscricaoRepository,
            EventoService eventoService,
            UsuarioService usuarioService) {
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.eventoService = eventoService;
        this.usuarioService = usuarioService;
    }

    /** RF10: Lista atividades do evento público com vagas restantes e indicação se o usuário está inscrito. */
    @Transactional(readOnly = true)
    public List<AtividadeDetalheView> listarDoEventoPublico(Long eventoId, String emailUsuarioOpcional) {
        Map<Long, Long> inscricaoPorAtividade = Map.of();
        if (emailUsuarioOpcional != null && !emailUsuarioOpcional.isBlank()) {
            Usuario usuario = usuarioService.buscarPorEmail(emailUsuarioOpcional);
            inscricaoPorAtividade = inscricaoRepository.findByUsuarioIdWithAtividade(usuario.getId()).stream()
                    .collect(Collectors.toMap(i -> i.getAtividade().getId(), Inscricao::getId, (a, b) -> a));
        }

        Map<Long, Long> mapaInscricoes = inscricaoPorAtividade;
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId).stream()
                .map(a -> {
                    long inscritos = inscricaoRepository.countByAtividadeId(a.getId());
                    long restantes = Math.max(0L, a.getVagas() - inscritos);
                    Long inscricaoId = mapaInscricoes.get(a.getId());
                    return new AtividadeDetalheView(
                            a.getId(),
                            a.getTitulo(),
                            a.getTipo(),
                            a.getMinistrante(),
                            a.getInicio(),
                            a.getFim(),
                            a.getCargaHoraria(),
                            a.getVagas(),
                            inscritos,
                            restantes,
                            inscricaoId != null,
                            inscricaoId);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AtividadeOrganizadorView> listarDoEventoOrganizador(Long eventoId, String emailOrganizador) {
        eventoService.buscarEventoDoOrganizador(eventoId, emailOrganizador);
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId).stream()
                .map(a -> new AtividadeOrganizadorView(
                        a.getId(),
                        a.getTitulo(),
                        a.getTipo(),
                        a.getMinistrante(),
                        a.getInicio(),
                        a.getFim(),
                        a.getCargaHoraria(),
                        a.getVagas(),
                        inscricaoRepository.countByAtividadeId(a.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Atividade buscarAtividadeDoOrganizador(Long eventoId, Long atividadeId, String emailOrganizador) {
        eventoService.buscarEventoDoOrganizador(eventoId, emailOrganizador);
        Atividade atividade = atividadeRepository.findWithEventoById(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new RecursoNaoEncontradoException("Atividade não pertence ao evento informado.");
        }
        return atividade;
    }

    @Transactional(readOnly = true)
    public AtividadeForm buscarForm(Long eventoId, Long atividadeId, String emailOrganizador) {
        Atividade atividade = buscarAtividadeDoOrganizador(eventoId, atividadeId, emailOrganizador);
        AtividadeForm form = new AtividadeForm();
        form.setTitulo(atividade.getTitulo());
        form.setTipo(atividade.getTipo());
        form.setMinistrante(atividade.getMinistrante());
        form.setInicio(atividade.getInicio());
        form.setFim(atividade.getFim());
        form.setCargaHoraria(atividade.getCargaHoraria());
        form.setVagas(atividade.getVagas());
        return form;
    }

    /** RF07 + RN02 + RS05: Cria atividade validando fim > início e período contido no evento. */
    @Transactional
    public Atividade criar(Long eventoId, AtividadeForm form, String emailOrganizador) {
        Evento evento = eventoService.buscarEventoDoOrganizador(eventoId, emailOrganizador);
        validarHorarioAtividade(form, evento);

        Atividade atividade = new Atividade(
                form.getTitulo().trim(),
                form.getTipo(),
                form.getMinistrante().trim(),
                form.getInicio(),
                form.getFim(),
                form.getCargaHoraria(),
                form.getVagas(),
                evento);
        return atividadeRepository.save(atividade);
    }

    /** RF07 + RN02 + RS05: Atualiza atividade garantindo integridade das vagas já ocupadas. */
    @Transactional
    public void atualizar(Long eventoId, Long atividadeId, AtividadeForm form, String emailOrganizador) {
        Atividade atividade = buscarAtividadeDoOrganizador(eventoId, atividadeId, emailOrganizador);
        validarHorarioAtividade(form, atividade.getEvento());

        long inscritosAtuais = inscricaoRepository.countByAtividadeId(atividadeId);
        if (form.getVagas() < inscritosAtuais) {
            throw new CadastroInvalidoException(
                    "vagas",
                    "Já existem " + inscritosAtuais + " participante(s) inscrito(s). O número de vagas não pode ser menor.");
        }

        atividade.setTitulo(form.getTitulo().trim());
        atividade.setTipo(form.getTipo());
        atividade.setMinistrante(form.getMinistrante().trim());
        atividade.setInicio(form.getInicio());
        atividade.setFim(form.getFim());
        atividade.setCargaHoraria(form.getCargaHoraria());
        atividade.setVagas(form.getVagas());
        atividadeRepository.save(atividade);
    }

    /** RF07 + RS05: Exclui atividade somente se não houver inscritos. */
    @Transactional
    public void excluir(Long eventoId, Long atividadeId, String emailOrganizador) {
        Atividade atividade = buscarAtividadeDoOrganizador(eventoId, atividadeId, emailOrganizador);
        if (inscricaoRepository.existsByAtividadeId(atividadeId)) {
            throw new RegraNegocioException("Não é possível excluir esta atividade porque já existem participantes inscritos.");
        }
        atividadeRepository.delete(atividade);
    }

    private static void validarHorarioAtividade(AtividadeForm form, Evento evento) {
        if (!form.getFim().isAfter(form.getInicio())) {
            throw new CadastroInvalidoException(
                    "fim",
                    "O horário de término da atividade deve ser posterior ao horário de início.");
        }
        if (form.getInicio().toLocalDate().isBefore(evento.getDataInicio())
                || form.getInicio().toLocalDate().isAfter(evento.getDataFim())) {
            throw new CadastroInvalidoException(
                    "inicio",
                    "O início da atividade deve estar dentro do período do evento ("
                            + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
        if (form.getFim().toLocalDate().isBefore(evento.getDataInicio())
                || form.getFim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new CadastroInvalidoException(
                    "fim",
                    "O término da atividade deve estar dentro do período do evento ("
                            + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
    }
}
