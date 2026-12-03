package br.com.ifce.eventif.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import br.com.ifce.eventif.entity.Atividade;
import br.com.ifce.eventif.entity.Categoria;
import br.com.ifce.eventif.entity.Evento;
import br.com.ifce.eventif.entity.Inscricao;
import br.com.ifce.eventif.entity.Perfil;
import br.com.ifce.eventif.entity.StatusEvento;
import br.com.ifce.eventif.entity.TipoAtividade;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.repository.AtividadeRepository;
import br.com.ifce.eventif.repository.CategoriaRepository;
import br.com.ifce.eventif.repository.EventoRepository;
import br.com.ifce.eventif.repository.InscricaoRepository;
import br.com.ifce.eventif.repository.PerfilRepository;
import br.com.ifce.eventif.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
class SegurancaEFluxosIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PerfilRepository perfilRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private AtividadeRepository atividadeRepository;

    @Autowired
    private InscricaoRepository inscricaoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario orgA;
    private Usuario orgB;
    private Usuario participante;
    private Categoria catSemana;
    private Evento eventoDeA;
    private Atividade atividadeDeA;

    @BeforeEach
    void prepararBanco() {
        inscricaoRepository.deleteAll();
        atividadeRepository.deleteAll();
        eventoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        Perfil pPart = perfilRepository.findByNome("ROLE_PARTICIPANTE")
                .orElseGet(() -> perfilRepository.save(new Perfil("ROLE_PARTICIPANTE")));
        Perfil pOrg = perfilRepository.findByNome("ROLE_ORGANIZADOR")
                .orElseGet(() -> perfilRepository.save(new Perfil("ROLE_ORGANIZADOR")));

        orgA = new Usuario("Organizador A", "orga@ifce.edu.br", passwordEncoder.encode("senha123"), true);
        orgA.getPerfis().add(pOrg);
        orgA = usuarioRepository.save(orgA);

        orgB = new Usuario("Organizador B", "orgb@ifce.edu.br", passwordEncoder.encode("senha123"), true);
        orgB.getPerfis().add(pOrg);
        orgB = usuarioRepository.save(orgB);

        participante = new Usuario("Lucas Aluno", "aluno@ifce.edu.br", passwordEncoder.encode("senha123"), true);
        participante.getPerfis().add(pPart);
        participante = usuarioRepository.save(participante);

        catSemana = categoriaRepository.save(new Categoria("Semana Acadêmica"));

        eventoDeA = eventoRepository.save(new Evento(
                "SEMINFO 2026",
                "Semana de Informática do IFCE",
                "Auditório Castelo Branco",
                LocalDate.now(),
                LocalDate.now().plusDays(4),
                StatusEvento.PUBLICADO,
                catSemana,
                orgA));

        atividadeDeA = atividadeRepository.save(new Atividade(
                "Palestra Java 21",
                TipoAtividade.PALESTRA,
                "Prof. Corneli",
                LocalDate.now().atTime(14, 0),
                LocalDate.now().atTime(16, 0),
                2,
                50,
                eventoDeA));
    }

    @Test
    void rs01Rs02Rs03LoginPeloFormularioAutenticaComBancoEBCrypt() throws Exception {
        mvc.perform(post("/login").with(csrf())
                        .param("username", "ALUNO@IFCE.EDU.BR")
                        .param("password", "senha123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("aluno@ifce.edu.br"))
                .andExpect(authenticated().withRoles("PARTICIPANTE"));
    }

    @Test
    void rf09Rf10RotasPublicasAcessiveisSemLogin() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SEMINFO 2026")));

        mvc.perform(get("/eventos/{id}", eventoDeA.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Palestra Java 21")));
    }

    @Test
    void rs04ProtecaoPorUrlEPerfil() throws Exception {
        // Anônimo redireciona para login
        mvc.perform(get("/minhas-inscricoes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Participante não acessa /organizador/** nem /admin/**
        mvc.perform(get("/organizador/eventos").with(user("aluno@ifce.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/admin/categorias").with(user("aluno@ifce.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isForbidden());

        // Organizador não acessa /minhas-inscricoes nem /admin/**
        mvc.perform(get("/minhas-inscricoes").with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/admin/usuarios").with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rs05TrocarIdNaUrlParaEventoDeOutroOrganizadorRetorna403() throws Exception {
        mvc.perform(get("/organizador/eventos/{id}/editar", eventoDeA.getId())
                        .with(user("orgb@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());

        mvc.perform(post("/organizador/eventos/{id}/publicar", eventoDeA.getId())
                        .with(user("orgb@ifce.edu.br").roles("ORGANIZADOR"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/organizador/eventos/{id}/excluir", eventoDeA.getId())
                        .with(user("orgb@ifce.edu.br").roles("ORGANIZADOR"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void fluxoCompletoInscricaoPresencaEncerramentoECertificadoPdf() throws Exception {
        // 1. Participante inscreve-se na atividade
        mvc.perform(post("/inscricoes/atividade/{id}", atividadeDeA.getId())
                        .param("eventoId", eventoDeA.getId().toString())
                        .with(user("aluno@ifce.edu.br").roles("PARTICIPANTE"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/eventos/" + eventoDeA.getId()));

        Inscricao inscricao = inscricaoRepository.findAll().get(0);

        // 2. Organizador A registra presença via checkbox
        mvc.perform(post("/organizador/eventos/{eid}/atividades/{aid}/presenca",
                        eventoDeA.getId(), atividadeDeA.getId())
                        .param("presentesIds", inscricao.getId().toString())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(inscricaoRepository.findById(inscricao.getId()).orElseThrow().isPresente()).isTrue();

        // 3. Organizador A encerra o evento
        mvc.perform(post("/organizador/eventos/{id}/encerrar", eventoDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // 4. Participante acessa certificado HTML e baixa PDF
        mvc.perform(get("/certificados/{id}", eventoDeA.getId())
                        .with(user("aluno@ifce.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lucas Aluno")))
                .andExpect(content().string(containsString("SEMINFO 2026")));

        MvcResult pdfResult = mvc.perform(get("/certificados/{id}/pdf", eventoDeA.getId())
                        .with(user("aluno@ifce.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();

        byte[] bytes = pdfResult.getResponse().getContentAsByteArray();
        assertThat(new String(bytes, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void todasAsTelasThymeleafRenderizamSemErrosEFluxosAdminOrganizadorFuncionam() throws Exception {
        // Telas públicas de auth + cadastro (RF01)
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Entrar no EventIF")));
        mvc.perform(get("/cadastro")).andExpect(status().isOk()).andExpect(content().string(containsString("Criar conta no EventIF")));

        mvc.perform(post("/cadastro").with(csrf())
                        .param("nome", "Novo Participante")
                        .param("email", "novo@ifce.edu.br")
                        .param("senha", "senha123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertThat(usuarioRepository.findByEmailWithPerfis("novo@ifce.edu.br"))
                .get()
                .satisfies(u -> assertThat(u.possuiPerfil("ROLE_PARTICIPANTE")).isTrue());

        // Telas de participante
        mvc.perform(get("/minhas-inscricoes").with(user("aluno@ifce.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Minhas Inscrições")));

        // Telas de organizador
        mvc.perform(get("/organizador/eventos").with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SEMINFO 2026")));

        mvc.perform(get("/organizador/eventos/novo").with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Novo Evento")));

        mvc.perform(get("/organizador/eventos/{id}/editar", eventoDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Evento")));

        mvc.perform(get("/organizador/eventos/{id}/atividades", eventoDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Palestra Java 21")));

        mvc.perform(get("/organizador/eventos/{id}/atividades/nova", eventoDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nova Atividade")));

        mvc.perform(get("/organizador/eventos/{eid}/atividades/{aid}/editar",
                        eventoDeA.getId(), atividadeDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Atividade")));

        mvc.perform(get("/organizador/eventos/{eid}/atividades/{aid}/presenca",
                        eventoDeA.getId(), atividadeDeA.getId())
                        .with(user("orga@ifce.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lista de Presença")));

        // Telas de administrador (RF03 e RF04)
        mvc.perform(get("/admin/categorias").with(user("admin@ifce.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Semana Acadêmica")));

        mvc.perform(get("/admin/categorias/nova").with(user("admin@ifce.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nova Categoria")));

        mvc.perform(get("/admin/categorias/{id}/editar", catSemana.getId())
                        .with(user("admin@ifce.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Categoria")));

        mvc.perform(get("/admin/usuarios").with(user("admin@ifce.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lucas Aluno")));

        mvc.perform(post("/admin/usuarios/{id}/organizador/conceder", participante.getId())
                        .with(user("admin@ifce.edu.br").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/usuarios"));

        assertThat(usuarioRepository.findByEmailWithPerfis("aluno@ifce.edu.br"))
                .get()
                .satisfies(u -> assertThat(u.possuiPerfil("ROLE_ORGANIZADOR")).isTrue());
    }
}
