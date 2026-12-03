package br.com.ifce.eventif.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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

/**
 * Carrega dados iniciais de demonstração na subida da aplicação (RT04 e RS07).
 */
@Component
@ConditionalOnProperty(name = "eventif.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            PerfilRepository perfilRepository,
            UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository,
            EventoRepository eventoRepository,
            AtividadeRepository atividadeRepository,
            InscricaoRepository inscricaoRepository,
            PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Perfil pParticipante = garantirPerfil("ROLE_PARTICIPANTE");
        Perfil pOrganizador = garantirPerfil("ROLE_ORGANIZADOR");
        Perfil pAdmin = garantirPerfil("ROLE_ADMIN");

        if (usuarioRepository.count() > 0) {
            return;
        }

        Usuario admin = criarUsuario("Administrador EventIF", "admin@ifce.edu.br", "admin123", pAdmin);
        Usuario carlos = criarUsuario("Prof. Carlos Eduardo Mendes", "carlos.mendes@ifce.edu.br", "org123", pOrganizador);
        Usuario ana = criarUsuario("Profa. Ana Paula Bezerra", "ana.bezerra@ifce.edu.br", "org123", pOrganizador);
        Usuario aluno = criarUsuario("Lucas Ferreira da Silva", "aluno@ifce.edu.br", "part123", pParticipante);

        Categoria catSemana = categoriaRepository.save(new Categoria("Semana Acadêmica"));
        Categoria catCongresso = categoriaRepository.save(new Categoria("Congresso e Simpósio"));
        Categoria catJornada = categoriaRepository.save(new Categoria("Jornada de Extensão"));

        // Evento 1 — Publicado (página 1)
        Evento seminfo = eventoRepository.save(new Evento(
                "XVII Semana de Informática do IFCE (SEMINFO 2026)",
                "Encontro anual do Departamento de Telemática e Computação com palestras técnicas, minicursos práticos e oficinas voltadas a estudantes, servidores e comunidade externa.",
                "Auditório Castelo Branco — IFCE Campus Maracanaú",
                LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 11),
                StatusEvento.PUBLICADO,
                catSemana,
                carlos));

        atividadeRepository.save(new Atividade(
                "Arquitetura Moderna com Spring Boot 3 e Java 21",
                TipoAtividade.PALESTRA,
                "Prof. Corneli Gomes Furtado Júnior",
                LocalDateTime.of(2026, 12, 7, 14, 0),
                LocalDateTime.of(2026, 12, 7, 16, 0),
                2,
                80,
                seminfo));

        atividadeRepository.save(new Atividade(
                "Minicurso Prático de Segurança Web com Spring Security 6",
                TipoAtividade.MINICURSO,
                "Prof. Carlos Eduardo Mendes",
                LocalDateTime.of(2026, 12, 8, 9, 0),
                LocalDateTime.of(2026, 12, 8, 12, 0),
                3,
                30,
                seminfo));

        atividadeRepository.save(new Atividade(
                "Oficina de Containerização com Docker e PostgreSQL/MySQL",
                TipoAtividade.OFICINA,
                "Me. Rafael Albuquerque",
                LocalDateTime.of(2026, 12, 9, 14, 0),
                LocalDateTime.of(2026, 12, 9, 18, 0),
                4,
                25,
                seminfo));

        // Evento 2 — Publicado (página 1)
        Evento congresso = eventoRepository.save(new Evento(
                "IV Congresso Cearense de Engenharia e Sustentabilidade",
                "Ciclo de apresentações científicas e mesas-redondas sobre energias renováveis, saneamento e infraestrutura urbana no Semiárido.",
                "Bloco de Pós-Graduação — IFCE Campus Maracanaú",
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 16),
                StatusEvento.PUBLICADO,
                catCongresso,
                ana));

        atividadeRepository.save(new Atividade(
                "Transição Energética e Hidrogênio Verde no Ceará",
                TipoAtividade.PALESTRA,
                "Profa. Ana Paula Bezerra",
                LocalDateTime.of(2026, 12, 14, 10, 0),
                LocalDateTime.of(2026, 12, 14, 12, 0),
                2,
                100,
                congresso));

        atividadeRepository.save(new Atividade(
                "Oficina de Eficiência Energética em Edificações Públicas",
                TipoAtividade.OFICINA,
                "Eng. Mariana Costa",
                LocalDateTime.of(2026, 12, 15, 14, 0),
                LocalDateTime.of(2026, 12, 15, 17, 0),
                3,
                20,
                congresso));

        // Evento 3 — Publicado (página 2, reproduzindo os 3 eventos publicados do print)
        Evento jornada = eventoRepository.save(new Evento(
                "III Jornada de Extensão e Inovação Tecnológica",
                "Mostra de projetos de extensão, incubação de startups acadêmicas e diálogo entre o IFCE e o setor produtivo cearense.",
                "Pátio Central e Salas Multimídia — IFCE Campus Maracanaú",
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 22),
                StatusEvento.PUBLICADO,
                catJornada,
                carlos));

        atividadeRepository.save(new Atividade(
                "Da Pesquisa Aplicada ao Produto Inovador",
                TipoAtividade.PALESTRA,
                "Dra. Juliana Nogueira",
                LocalDateTime.of(2026, 12, 21, 9, 0),
                LocalDateTime.of(2026, 12, 21, 11, 0),
                2,
                60,
                jornada));

        // Evento 4 — Encerrado (permite testar emissão imediata de certificado e PDF pelo participante)
        Evento workshopPassado = eventoRepository.save(new Evento(
                "Workshop de Desenvolvimento Web Seguro 2026",
                "Evento intensivo de boas práticas em aplicações corporativas Java, persistência relacional e testes automatizados.",
                "Laboratório de Redes — IFCE Campus Maracanaú",
                LocalDate.of(2026, 10, 15),
                LocalDate.of(2026, 10, 16),
                StatusEvento.ENCERRADO,
                catSemana,
                carlos));

        Atividade atvPassada1 = atividadeRepository.save(new Atividade(
                "Boas Práticas com Spring Data JPA e Flyway",
                TipoAtividade.MINICURSO,
                "Prof. Carlos Eduardo Mendes",
                LocalDateTime.of(2026, 10, 15, 14, 0),
                LocalDateTime.of(2026, 10, 15, 18, 0),
                4,
                30,
                workshopPassado));

        Atividade atvPassada2 = atividadeRepository.save(new Atividade(
                "Testes Automatizados com JUnit 5 e MockMvc",
                TipoAtividade.OFICINA,
                "Prof. Carlos Eduardo Mendes",
                LocalDateTime.of(2026, 10, 16, 14, 0),
                LocalDateTime.of(2026, 10, 16, 17, 0),
                3,
                30,
                workshopPassado));

        inscricaoRepository.save(new Inscricao(LocalDateTime.of(2026, 10, 10, 9, 30), true, aluno, atvPassada1));
        inscricaoRepository.save(new Inscricao(LocalDateTime.of(2026, 10, 10, 9, 35), true, aluno, atvPassada2));

        // Evento 5 — Rascunho (para o organizador testar publicação)
        Evento rascunho = eventoRepository.save(new Evento(
                "Simpósio de Robótica Educacional do IFCE",
                "Programação preliminar voltada à automação e robótica com plataformas abertas no ensino técnico e superior.",
                "Laboratório de Automação — IFCE Campus Maracanaú",
                LocalDate.of(2027, 1, 18),
                LocalDate.of(2027, 1, 19),
                StatusEvento.RASCUNHO,
                catCongresso,
                ana));

        atividadeRepository.save(new Atividade(
                "Introdução a Sistemas Embarcados com ESP32",
                TipoAtividade.OFICINA,
                "Profa. Ana Paula Bezerra",
                LocalDateTime.of(2027, 1, 18, 14, 0),
                LocalDateTime.of(2027, 1, 18, 17, 0),
                3,
                20,
                rascunho));

        // Apenas evita warning de variável não usada caso o compilador verifique
        if (admin.getId() == null) {
            throw new IllegalStateException("Falha ao inicializar administrador.");
        }
    }

    private Perfil garantirPerfil(String nome) {
        return perfilRepository.findByNome(nome)
                .orElseGet(() -> perfilRepository.save(new Perfil(nome)));
    }

    private Usuario criarUsuario(String nome, String email, String senhaPura, Perfil perfil) {
        Usuario u = new Usuario(nome, email, passwordEncoder.encode(senhaPura), true);
        u.getPerfis().add(perfil);
        return usuarioRepository.save(u);
    }
}
