package br.com.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.ifce.eventif.dto.CertificadoView;
import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Categoria;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.Inscricao;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.TipoAtividade;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.AcessoNegadoRecursoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.EventoRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

class InscricaoCertificadoServiceTest {

    private InscricaoRepository inscricaoRepository;
    private AtividadeRepository atividadeRepository;
    private EventoRepository eventoRepository;
    private AtividadeService atividadeService;
    private UsuarioService usuarioService;

    private Clock clockFixo;
    private InscricaoService inscricaoService;
    private CertificadoService certificadoService;

    private Usuario participante;
    private Usuario outroParticipante;
    private Usuario organizador;
    private Evento eventoPublicado;
    private Atividade atividade;

    @BeforeEach
    void setUp() {
        inscricaoRepository = mock(InscricaoRepository.class);
        atividadeRepository = mock(AtividadeRepository.class);
        eventoRepository = mock(EventoRepository.class);
        atividadeService = mock(AtividadeService.class);
        usuarioService = mock(UsuarioService.class);

        // Relógio fixo em 2026-12-07 10:00 (America/Fortaleza)
        ZoneId zona = ZoneId.of("America/Fortaleza");
        clockFixo = Clock.fixed(Instant.parse("2026-12-07T13:00:00Z"), zona);

        inscricaoService = new InscricaoService(
                inscricaoRepository, atividadeRepository, atividadeService, usuarioService, clockFixo);
        certificadoService = new CertificadoService(
                eventoRepository, inscricaoRepository, usuarioService, clockFixo);

        participante = new Usuario("Lucas", "lucas@ifce.edu.br", "hash", true);
        ReflectionTestUtils.setField(participante, "id", 1L);

        outroParticipante = new Usuario("Carla", "carla@ifce.edu.br", "hash", true);
        ReflectionTestUtils.setField(outroParticipante, "id", 2L);

        organizador = new Usuario("Prof. Carlos", "carlos@ifce.edu.br", "hash", true);
        ReflectionTestUtils.setField(organizador, "id", 3L);

        Categoria cat = new Categoria("Semana Acadêmica");
        eventoPublicado = new Evento("SEMINFO 2026", "Descrição", "Auditório",
                LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11),
                StatusEvento.PUBLICADO, cat, organizador);
        ReflectionTestUtils.setField(eventoPublicado, "id", 10L);

        atividade = new Atividade("Palestra Spring", TipoAtividade.PALESTRA, "Prof. Corneli",
                LocalDateTime.of(2026, 12, 7, 14, 0),
                LocalDateTime.of(2026, 12, 7, 16, 0),
                2, 30, eventoPublicado);
        ReflectionTestUtils.setField(atividade, "id", 100L);
    }

    @Test
    void rn03RecusaInscricaoQuandoEventoNaoEstaPublicado() {
        eventoPublicado.setStatus(StatusEvento.RASCUNHO);
        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(atividadeRepository.findWithEventoById(100L)).thenReturn(Optional.of(atividade));

        assertThatThrownBy(() -> inscricaoService.inscrever(100L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("publicados");
    }

    @Test
    void rn04RecusaInscricaoDuplicadaNaMesmaAtividade() {
        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(atividadeRepository.findWithEventoById(100L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 100L)).thenReturn(true);

        assertThatThrownBy(() -> inscricaoService.inscrever(100L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já está inscrito");
    }

    @Test
    void rn05RecusaInscricaoQuandoVagasEstaoEsgotadas() {
        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(atividadeRepository.findWithEventoById(100L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 100L)).thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(100L)).thenReturn(30L);

        assertThatThrownBy(() -> inscricaoService.inscrever(100L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("esgotadas");
    }

    @Test
    void ex02ImpedeInscricaoEmAtividadesComHorariosSobrepostos() {
        Atividade paralela = new Atividade("Oficina Docker", TipoAtividade.OFICINA, "Rafael",
                LocalDateTime.of(2026, 12, 7, 15, 0),
                LocalDateTime.of(2026, 12, 7, 17, 0),
                2, 20, eventoPublicado);
        ReflectionTestUtils.setField(paralela, "id", 101L);

        Inscricao existente = new Inscricao(LocalDateTime.of(2026, 12, 1, 9, 0), false, participante, paralela);

        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(atividadeRepository.findWithEventoById(100L)).thenReturn(Optional.of(atividade));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 100L)).thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(100L)).thenReturn(5L);
        when(inscricaoRepository.findByUsuarioIdWithAtividade(1L)).thenReturn(List.of(existente));

        assertThatThrownBy(() -> inscricaoService.inscrever(100L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Conflito de horário");
    }

    @Test
    void rn06CancelamentoPermitidoAntesDoInicioERecusadoAposInicio() {
        Inscricao futura = new Inscricao(LocalDateTime.of(2026, 12, 1, 9, 0), false, participante, atividade);
        ReflectionTestUtils.setField(futura, "id", 50L);

        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(inscricaoRepository.findWithDetalhesById(50L)).thenReturn(Optional.of(futura));

        inscricaoService.cancelar(50L, "lucas@ifce.edu.br");
        verify(inscricaoRepository).delete(futura);

        // Atividade já iniciada às 09:00 (relógio está em 10:00)
        atividade.setInicio(LocalDateTime.of(2026, 12, 7, 9, 0));
        atividade.setFim(LocalDateTime.of(2026, 12, 7, 11, 0));

        assertThatThrownBy(() -> inscricaoService.cancelar(50L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("após o início");
    }

    @Test
    void rs06RecusaCancelamentoDeInscricaoDeOutroParticipante() {
        Inscricao inscricaoDeCarla = new Inscricao(LocalDateTime.of(2026, 12, 1, 9, 0), false, outroParticipante, atividade);
        ReflectionTestUtils.setField(inscricaoDeCarla, "id", 51L);

        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(inscricaoRepository.findWithDetalhesById(51L)).thenReturn(Optional.of(inscricaoDeCarla));

        assertThatThrownBy(() -> inscricaoService.cancelar(51L, "lucas@ifce.edu.br"))
                .isInstanceOf(AcessoNegadoRecursoException.class);
    }

    @Test
    void rn07CertificadoExigeEventoEncerradoEPresencaESomaCargaHoraria() {
        when(usuarioService.buscarPorEmail("lucas@ifce.edu.br")).thenReturn(participante);
        when(eventoRepository.findWithDetalhesById(10L)).thenReturn(Optional.of(eventoPublicado));

        // Ainda PUBLICADO -> recusa
        assertThatThrownBy(() -> certificadoService.gerarCertificado(10L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("encerramento");

        // ENCERRADO sem presença -> recusa
        eventoPublicado.setStatus(StatusEvento.ENCERRADO);
        when(inscricaoRepository.findPresentesByUsuarioAndEvento(1L, 10L)).thenReturn(List.of());

        assertThatThrownBy(() -> certificadoService.gerarCertificado(10L, "lucas@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("presença");

        // ENCERRADO com 2 atividades presentes (2h + 3h = 5h) -> gera certificado
        Atividade oficina = new Atividade("Oficina", TipoAtividade.OFICINA, "Rafael",
                LocalDateTime.of(2026, 12, 8, 14, 0),
                LocalDateTime.of(2026, 12, 8, 17, 0),
                3, 25, eventoPublicado);
        Inscricao i1 = new Inscricao(LocalDateTime.of(2026, 12, 1, 10, 0), true, participante, atividade);
        Inscricao i2 = new Inscricao(LocalDateTime.of(2026, 12, 1, 10, 5), true, participante, oficina);

        when(inscricaoRepository.findPresentesByUsuarioAndEvento(1L, 10L)).thenReturn(List.of(i1, i2));

        CertificadoView cert = certificadoService.gerarCertificado(10L, "lucas@ifce.edu.br");
        assertThat(cert.cargaHorariaTotal()).isEqualTo(5);
        assertThat(cert.atividades()).hasSize(2);
        assertThat(cert.codigoVerificacao()).startsWith("IFCE-");
    }

    @Test
    void naoPermiteRegistrarPresencaAntesDaDataDaAtividade() {
        // Relógio fixo em 2026-12-07; evento já iniciou em 07/12, mas a atividade é em 09/12.
        Atividade atvFutura = new Atividade("Palestra Dia 09", TipoAtividade.PALESTRA, "Prof",
                LocalDateTime.of(2026, 12, 9, 14, 0),
                LocalDateTime.of(2026, 12, 9, 16, 0),
                2, 30, eventoPublicado);
        ReflectionTestUtils.setField(atvFutura, "id", 200L);

        when(atividadeService.buscarAtividadeDoOrganizador(10L, 200L, "carlos@ifce.edu.br"))
                .thenReturn(atvFutura);

        assertThatThrownBy(() -> inscricaoService.registrarPresenca(10L, 200L, List.of(1L), "carlos@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("data da atividade");

        // Na data da atividade (2026-12-07), o registro é permitido
        Inscricao inscricao = new Inscricao(LocalDateTime.of(2026, 12, 1, 9, 0), false, participante, atividade);
        ReflectionTestUtils.setField(inscricao, "id", 300L);
        when(atividadeService.buscarAtividadeDoOrganizador(10L, 100L, "carlos@ifce.edu.br"))
                .thenReturn(atividade);
        when(inscricaoRepository.findByAtividadeIdWithUsuario(100L)).thenReturn(List.of(inscricao));

        inscricaoService.registrarPresenca(10L, 100L, List.of(300L), "carlos@ifce.edu.br");
        assertThat(inscricao.isPresente()).isTrue();
    }
}
