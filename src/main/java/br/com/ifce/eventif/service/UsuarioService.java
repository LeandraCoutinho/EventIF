package br.com.ifce.eventif.service;

import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.ifce.eventif.dto.CadastroUsuarioForm;
import br.com.ifce.eventif.dto.UsuarioAdminView;
import br.com.ifce.eventif.entity.Perfil;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.com.ifce.eventif.exception.RegraNegocioException;
import br.com.ifce.eventif.repository.PerfilRepository;
import br.com.ifce.eventif.repository.UsuarioRepository;

@Service
public class UsuarioService {

    public static final String ROLE_PARTICIPANTE = "ROLE_PARTICIPANTE";
    public static final String ROLE_ORGANIZADOR = "ROLE_ORGANIZADOR";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PerfilRepository perfilRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** RF01 + RN01: Cadastro público de conta com perfil ROLE_PARTICIPANTE e e-mail único. */
    @Transactional
    public Usuario cadastrarParticipante(CadastroUsuarioForm form) {
        String emailNormalizado = normalizarEmail(form.getEmail());
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new CadastroInvalidoException("email", "Já existe uma conta cadastrada com este e-mail.");
        }

        Perfil perfilParticipante = buscarPerfil(ROLE_PARTICIPANTE);
        Usuario usuario = new Usuario(
                form.getNome().trim(),
                emailNormalizado,
                passwordEncoder.encode(form.getSenha()),
                true);
        usuario.getPerfis().add(perfilParticipante);
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        String emailNormalizado = normalizarEmail(email);
        return usuarioRepository.findByEmailWithPerfis(emailNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário autenticado não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminView> listarParaAdmin() {
        return usuarioRepository.findAllWithPerfisOrderByNomeAsc().stream()
                .map(u -> new UsuarioAdminView(
                        u.getId(),
                        u.getNome(),
                        u.getEmail(),
                        u.isAtivo(),
                        u.possuiPerfil(ROLE_ORGANIZADOR),
                        u.possuiPerfil(ROLE_ADMIN),
                        u.getPerfis().stream()
                                .map(p -> formatarNomePerfil(p.getNome()))
                                .sorted()
                                .toList()))
                .toList();
    }

    /** RF04: Concede o perfil de organizador a um usuário existente. */
    @Transactional
    public void concederOrganizador(Long usuarioId) {
        Usuario usuario = buscarPorIdComPerfis(usuarioId);
        if (usuario.possuiPerfil(ROLE_ORGANIZADOR)) {
            throw new RegraNegocioException("Este usuário já possui o perfil de Organizador.");
        }
        usuario.getPerfis().add(buscarPerfil(ROLE_ORGANIZADOR));
        usuarioRepository.save(usuario);
    }

    /** RF04: Retira o perfil de organizador de um usuário. */
    @Transactional
    public void retirarOrganizador(Long usuarioId) {
        Usuario usuario = buscarPorIdComPerfis(usuarioId);
        if (!usuario.possuiPerfil(ROLE_ORGANIZADOR)) {
            throw new RegraNegocioException("Este usuário não possui o perfil de Organizador.");
        }
        usuario.getPerfis().removeIf(p -> p.getNome().equals(ROLE_ORGANIZADOR));
        usuarioRepository.save(usuario);
    }

    private Usuario buscarPorIdComPerfis(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        usuario.getPerfis().size();
        return usuario;
    }

    private Perfil buscarPerfil(String nome) {
        return perfilRepository.findByNome(nome)
                .orElseThrow(() -> new IllegalStateException("Perfil obrigatório não encontrado: " + nome));
    }

    public static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatarNomePerfil(String nome) {
        return switch (nome) {
            case ROLE_ADMIN -> "Administrador";
            case ROLE_ORGANIZADOR -> "Organizador";
            case ROLE_PARTICIPANTE -> "Participante";
            default -> nome;
        };
    }
}
