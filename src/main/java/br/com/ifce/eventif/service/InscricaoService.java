package br.com.ifce.eventif.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.InscricoesPorEventoView;
import br.com.ifce.eventif.dto.InscricoesPorEventoView.ItemInscricaoView;
import br.com.ifce.eventif.dto.InscritoPresencaView;
import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.Inscricao;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.AcessoNegadoRecursoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final AtividadeService atividadeService;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public InscricaoService(
            InscricaoRepository inscricaoRepository,
            AtividadeRepository atividadeRepository,
            AtividadeService atividadeService,
            UsuarioService usuarioService,
            Clock clock) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.atividadeService = atividadeService;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    /**
     * RF11 + RN03 + RN04 + RN05 + EX02 + RS06:
     * Inscreve o participante autenticado aplicando todas as regras de negócio no servidor.
     */
    @Transactional
    public Long inscrever(Long atividadeId, String emailParticipante) {
        Usuario participante = usuarioService.buscarPorEmail(emailParticipante);
        Atividade atividade = atividadeRepository.findWithEventoById(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));

        // RN03: Só aceita inscrição em atividade de evento PUBLICADO.
        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Só é possível se inscrever em atividades de eventos publicados.");
        }

        // RN04: Um participante não pode se inscrever duas vezes na mesma atividade.
        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(participante.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }

        // RN05: Não há inscrição em atividade com vagas esgotadas.
        long totalInscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (totalInscritos >= atividade.getVagas()) {
            throw new RegraNegocioException("As vagas para esta atividade estão esgotadas.");
        }

        // EX02: Impedir inscrição em atividades com horários sobrepostos.
        List<Inscricao> inscricoesAtuais = inscricaoRepository.findByUsuarioIdWithAtividade(participante.getId());
        for (Inscricao existente : inscricoesAtuais) {
            Atividade outra = existente.getAtividade();
            boolean sobrepoe = outra.getInicio().isBefore(atividade.getFim())
                    && atividade.getInicio().isBefore(outra.getFim());
            if (sobrepoe) {
                throw new RegraNegocioException(
                        "Conflito de horário: você já está inscrito em \"" + outra.getTitulo() + "\" no mesmo período.");
            }
        }

        Inscricao nova = new Inscricao(LocalDateTime.now(clock), false, participante, atividade);
        inscricaoRepository.save(nova);
        return atividade.getEvento().getId();
    }

    /**
     * RF12 + RN06 + RS06:
     * Cancela inscrição do próprio participante se a atividade ainda não começou.
     */
    @Transactional
    public void cancelar(Long inscricaoId, String emailParticipante) {
        Usuario participante = usuarioService.buscarPorEmail(emailParticipante);
        Inscricao inscricao = inscricaoRepository.findWithDetalhesById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada."));

        if (!inscricao.getUsuario().getId().equals(participante.getId())) {
            throw new AcessoNegadoRecursoException("Você só pode cancelar suas próprias inscrições.");
        }

        // RN06: Cancelamento só é permitido antes do início da atividade.
        LocalDateTime agora = LocalDateTime.now(clock);
        if (!agora.isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraNegocioException("Não é possível cancelar a inscrição após o início da atividade.");
        }

        inscricaoRepository.delete(inscricao);
    }

    /** RF13 + RS06: Lista inscrições do participante agrupadas por evento. */
    @Transactional(readOnly = true)
    public List<InscricoesPorEventoView> listarMinhasInscricoes(String emailParticipante) {
        Usuario participante = usuarioService.buscarPorEmail(emailParticipante);
        List<Inscricao> inscricoes = inscricaoRepository.findByUsuarioIdWithDetalhes(participante.getId());
        LocalDateTime agora = LocalDateTime.now(clock);

        Map<Long, List<Inscricao>> agrupado = new LinkedHashMap<>();
        for (Inscricao inscricao : inscricoes) {
            Long eventoId = inscricao.getAtividade().getEvento().getId();
            agrupado.computeIfAbsent(eventoId, k -> new ArrayList<>()).add(inscricao);
        }

        List<InscricoesPorEventoView> resultado = new ArrayList<>();
        for (List<Inscricao> grupo : agrupado.values()) {
            Evento evento = grupo.get(0).getAtividade().getEvento();
            int cargaPresente = grupo.stream()
                    .filter(Inscricao::isPresente)
                    .mapToInt(i -> i.getAtividade().getCargaHoraria())
                    .sum();
            boolean temPresenca = grupo.stream().anyMatch(Inscricao::isPresente);
            boolean certificadoDisponivel = evento.getStatus() == StatusEvento.ENCERRADO && temPresenca;

            List<ItemInscricaoView> itens = grupo.stream()
                    .map(i -> new ItemInscricaoView(
                            i.getId(),
                            i.getAtividade().getId(),
                            i.getAtividade().getTitulo(),
                            i.getAtividade().getTipo(),
                            i.getAtividade().getMinistrante(),
                            i.getAtividade().getInicio(),
                            i.getAtividade().getFim(),
                            i.getAtividade().getCargaHoraria(),
                            i.getDataHora(),
                            i.isPresente(),
                            agora.isBefore(i.getAtividade().getInicio())))
                    .toList();

            resultado.add(new InscricoesPorEventoView(
                    evento.getId(),
                    evento.getTitulo(),
                    evento.getCategoria().getNome(),
                    evento.getLocal(),
                    evento.getDataInicio(),
                    evento.getDataFim(),
                    evento.getStatus(),
                    certificadoDisponivel,
                    cargaPresente,
                    itens));
        }

        return resultado;
    }

    /** RF08 + RS05: Lista inscritos da atividade para controle de presença do organizador dono. */
    @Transactional(readOnly = true)
    public List<InscritoPresencaView> listarInscritosParaPresenca(Long eventoId, Long atividadeId, String emailOrganizador) {
        atividadeService.buscarAtividadeDoOrganizador(eventoId, atividadeId, emailOrganizador);
        return inscricaoRepository.findByAtividadeIdWithUsuario(atividadeId).stream()
                .map(i -> new InscritoPresencaView(
                        i.getId(),
                        i.getUsuario().getNome(),
                        i.getUsuario().getEmail(),
                        i.getDataHora(),
                        i.isPresente()))
                .toList();
    }

    public boolean podeRegistrarPresenca(Atividade atividade) {
        return !LocalDate.now(clock).isBefore(atividade.getInicio().toLocalDate());
    }

    /** RF08 + RS05: Atualiza presença via checkboxes para inscritos da atividade do organizador dono. */
    @Transactional
    public void registrarPresenca(Long eventoId, Long atividadeId, List<Long> presentesIds, String emailOrganizador) {
        Atividade atividade = atividadeService.buscarAtividadeDoOrganizador(eventoId, atividadeId, emailOrganizador);
        if (atividade.getEvento().getStatus() == StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Publique o evento antes de registrar presenças.");
        }
        if (!podeRegistrarPresenca(atividade)) {
            String dataAtividade = atividade.getInicio().toLocalDate()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            throw new RegraNegocioException(
                    "Só é possível registrar presença a partir da data da atividade (" + dataAtividade + ").");
        }

        Set<Long> selecionados = presentesIds == null ? Set.of() : new HashSet<>(presentesIds);
        List<Inscricao> inscricoes = inscricaoRepository.findByAtividadeIdWithUsuario(atividadeId);
        for (Inscricao inscricao : inscricoes) {
            inscricao.setPresente(selecionados.contains(inscricao.getId()));
        }
        inscricaoRepository.saveAll(inscricoes);
    }
}
