package br.com.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.ifce.eventif.dto.AtividadeForm;
import br.com.ifce.eventif.dto.EventoForm;
import br.com.ifce.eventif.entity.Categoria;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.TipoAtividade;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.AcessoNegadoRecursoException;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.EventoRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;

class EventoAtividadeServiceTest {

    private EventoRepository eventoRepository;
    private AtividadeRepository atividadeRepository;
    private InscricaoRepository inscricaoRepository;
    private CategoriaService categoriaService;
    private UsuarioService usuarioService;

    private EventoService eventoService;
    private AtividadeService atividadeService;

    private Usuario orgA;
    private Usuario orgB;
    private Categoria categoria;

    @BeforeEach
    void setUp() {
        eventoRepository = mock(EventoRepository.class);
        atividadeRepository = mock(AtividadeRepository.class);
        inscricaoRepository = mock(InscricaoRepository.class);
        categoriaService = mock(CategoriaService.class);
        usuarioService = mock(UsuarioService.class);

        eventoService = new EventoService(
                eventoRepository, atividadeRepository, inscricaoRepository, categoriaService, usuarioService);
        atividadeService = new AtividadeService(
                atividadeRepository, inscricaoRepository, eventoService, usuarioService);

        orgA = new Usuario("Organizador A", "orga@ifce.edu.br", "hash", true);
        ReflectionTestUtils.setField(orgA, "id", 1L);

        orgB = new Usuario("Organizador B", "orgb@ifce.edu.br", "hash", true);
        ReflectionTestUtils.setField(orgB, "id", 2L);

        categoria = new Categoria("Semana Acadêmica");
        ReflectionTestUtils.setField(categoria, "id", 1L);
    }

    @Test
    void rf05EventoNasceEmRascunho() {
        EventoForm form = new EventoForm();
        form.setTitulo("SEMINFO 2026");
        form.setDescricao("Semana de Informática");
        form.setLocal("Auditório");
        form.setCategoriaId(1L);
        form.setDataInicio(LocalDate.of(2026, 12, 7));
        form.setDataFim(LocalDate.of(2026, 12, 11));

        when(usuarioService.buscarPorEmail("orga@ifce.edu.br")).thenReturn(orgA);
        when(categoriaService.buscarPorId(1L)).thenReturn(categoria);
        when(eventoRepository.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));

        Evento criado = eventoService.criar(form, "orga@ifce.edu.br");

        assertThat(criado.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
        assertThat(criado.getOrganizador()).isSameAs(orgA);
    }

    @Test
    void rn02RecusaEventoComDataFimAnteriorADataInicio() {
        EventoForm form = new EventoForm();
        form.setTitulo("SEMINFO");
        form.setDescricao("Desc");
        form.setLocal("Local");
        form.setCategoriaId(1L);
        form.setDataInicio(LocalDate.of(2026, 12, 10));
        form.setDataFim(LocalDate.of(2026, 12, 9));

        assertThatThrownBy(() -> eventoService.criar(form, "orga@ifce.edu.br"))
                .isInstanceOf(CadastroInvalidoException.class)
                .extracting("campo").isEqualTo("dataFim");
    }

    @Test
    void rn02RecusaAtividadeForaDoPeriodoDoEventoOuComFimMenorQueInicio() {
        Evento evento = new Evento("SEMINFO", "Desc", "Auditório",
                LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11),
                StatusEvento.RASCUNHO, categoria, orgA);
        ReflectionTestUtils.setField(evento, "id", 10L);

        when(usuarioService.buscarPorEmail("orga@ifce.edu.br")).thenReturn(orgA);
        when(eventoRepository.findWithDetalhesById(10L)).thenReturn(Optional.of(evento));

        AtividadeForm horarioInvalido = new AtividadeForm();
        horarioInvalido.setTitulo("Palestra");
        horarioInvalido.setTipo(TipoAtividade.PALESTRA);
        horarioInvalido.setMinistrante("Prof");
        horarioInvalido.setInicio(LocalDateTime.of(2026, 12, 8, 16, 0));
        horarioInvalido.setFim(LocalDateTime.of(2026, 12, 8, 16, 0));
        horarioInvalido.setCargaHoraria(2);
        horarioInvalido.setVagas(30);

        assertThatThrownBy(() -> atividadeService.criar(10L, horarioInvalido, "orga@ifce.edu.br"))
                .isInstanceOf(CadastroInvalidoException.class)
                .extracting("campo").isEqualTo("fim");

        AtividadeForm foraDoEvento = new AtividadeForm();
        foraDoEvento.setTitulo("Palestra");
        foraDoEvento.setTipo(TipoAtividade.PALESTRA);
        foraDoEvento.setMinistrante("Prof");
        foraDoEvento.setInicio(LocalDateTime.of(2026, 12, 12, 10, 0));
        foraDoEvento.setFim(LocalDateTime.of(2026, 12, 12, 12, 0));
        foraDoEvento.setCargaHoraria(2);
        foraDoEvento.setVagas(30);

        assertThatThrownBy(() -> atividadeService.criar(10L, foraDoEvento, "orga@ifce.edu.br"))
                .isInstanceOf(CadastroInvalidoException.class)
                .extracting("campo").isEqualTo("inicio");
    }

    @Test
    void rs05OrganizadorNaoPodeAlterarEventoDeOutroOrganizador() {
        Evento eventoDeA = new Evento("Evento A", "Desc", "Auditório",
                LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11),
                StatusEvento.RASCUNHO, categoria, orgA);
        ReflectionTestUtils.setField(eventoDeA, "id", 10L);

        when(usuarioService.buscarPorEmail("orgb@ifce.edu.br")).thenReturn(orgB);
        when(eventoRepository.findWithDetalhesById(10L)).thenReturn(Optional.of(eventoDeA));

        assertThatThrownBy(() -> eventoService.publicar(10L, "orgb@ifce.edu.br"))
                .isInstanceOf(AcessoNegadoRecursoException.class);
    }

    @Test
    void rf06PublicaEEncerraEventoDoProprioOrganizador() {
        Evento evento = new Evento("Evento A", "Desc", "Auditório",
                LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11),
                StatusEvento.RASCUNHO, categoria, orgA);
        ReflectionTestUtils.setField(evento, "id", 10L);

        when(usuarioService.buscarPorEmail("orga@ifce.edu.br")).thenReturn(orgA);
        when(eventoRepository.findWithDetalhesById(10L)).thenReturn(Optional.of(evento));

        eventoService.publicar(10L, "orga@ifce.edu.br");
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.PUBLICADO);

        eventoService.encerrar(10L, "orga@ifce.edu.br");
        assertThat(evento.getStatus()).isEqualTo(StatusEvento.ENCERRADO);
        verify(eventoRepository, org.mockito.Mockito.times(2)).save(evento);
    }
}
