package br.com.ifce.eventif.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.CertificadoView;
import br.com.ifce.eventif.dto.CertificadoView.AtividadeCertificadaView;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.Inscricao;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.EventoRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

@Service
public class CertificadoService {

    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public CertificadoService(
            EventoRepository eventoRepository,
            InscricaoRepository inscricaoRepository,
            UsuarioService usuarioService,
            Clock clock) {
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    /**
     * RF14 + RN07 + RS06:
     * Gera dados do certificado apenas se evento estiver ENCERRADO e participante tiver >= 1 presença.
     */
    @Transactional(readOnly = true)
    public CertificadoView gerarCertificado(Long eventoId, String emailParticipante) {
        Usuario participante = usuarioService.buscarPorEmail(emailParticipante);
        Evento evento = eventoRepository.findWithDetalhesById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));

        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado só fica disponível após o encerramento do evento.");
        }

        List<Inscricao> presentes = inscricaoRepository.findPresentesByUsuarioAndEvento(participante.getId(), eventoId);
        if (presentes.isEmpty()) {
            throw new RegraNegocioException("Certificado indisponível: não há presença registrada em atividades deste evento.");
        }

        int cargaHorariaTotal = presentes.stream()
                .mapToInt(i -> i.getAtividade().getCargaHoraria())
                .sum();

        List<AtividadeCertificadaView> atividades = presentes.stream()
                .map(i -> new AtividadeCertificadaView(
                        i.getAtividade().getTitulo(),
                        i.getAtividade().getTipo(),
                        i.getAtividade().getMinistrante(),
                        i.getAtividade().getInicio(),
                        i.getAtividade().getCargaHoraria()))
                .toList();

        String codigo = gerarCodigoVerificacao(evento.getId(), participante.getId(), cargaHorariaTotal);

        return new CertificadoView(
                evento.getId(),
                participante.getNome(),
                participante.getEmail(),
                evento.getTitulo(),
                evento.getLocal(),
                evento.getCategoria().getNome(),
                evento.getOrganizador().getNome(),
                evento.getDataInicio(),
                evento.getDataFim(),
                cargaHorariaTotal,
                LocalDate.now(clock),
                codigo,
                atividades);
    }

    private static String gerarCodigoVerificacao(Long eventoId, Long usuarioId, int cargaHoraria) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(("IFCE-EVENTIF-" + eventoId + "-" + usuarioId + "-" + cargaHoraria)
                    .getBytes(StandardCharsets.UTF_8));
            return "IFCE-" + HexFormat.of().formatHex(hash).substring(0, 12).toUpperCase();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Erro ao calcular código de verificação.", e);
        }
    }
}
