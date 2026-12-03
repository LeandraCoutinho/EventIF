package br.com.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.ifce.eventif.dto.CadastroUsuarioForm;
import br.com.ifce.eventif.entity.Perfil;
import br.com.ifce.eventif.entity.Usuario;
import br.com.ifce.eventif.exception.CadastroInvalidoException;
import br.com.ifce.eventif.repository.PerfilRepository;
import br.com.ifce.eventif.repository.UsuarioRepository;

class UsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private PerfilRepository perfilRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        perfilRepository = mock(PerfilRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        service = new UsuarioService(usuarioRepository, perfilRepository, passwordEncoder);
    }

    @Test
    void cadastrarParticipanteNormalizaDadosCriptografaSenhaEAtribuiRoleParticipante() {
        CadastroUsuarioForm form = new CadastroUsuarioForm();
        form.setNome("  Maria Clara  ");
        form.setEmail(" MARIA@IFCE.EDU.BR ");
        form.setSenha("segredo123");

        when(usuarioRepository.existsByEmail("maria@ifce.edu.br")).thenReturn(false);
        when(perfilRepository.findByNome(UsuarioService.ROLE_PARTICIPANTE))
                .thenReturn(Optional.of(new Perfil(UsuarioService.ROLE_PARTICIPANTE)));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario salvo = service.cadastrarParticipante(form);

        assertThat(salvo.getNome()).isEqualTo("Maria Clara");
        assertThat(salvo.getEmail()).isEqualTo("maria@ifce.edu.br");
        assertThat(salvo.isAtivo()).isTrue();
        assertThat(passwordEncoder.matches("segredo123", salvo.getSenha())).isTrue();
        assertThat(salvo.possuiPerfil(UsuarioService.ROLE_PARTICIPANTE)).isTrue();
    }

    @Test
    void rn01RecusaEmailDuplicadoIgnorandoMaiusculas() {
        CadastroUsuarioForm form = new CadastroUsuarioForm();
        form.setNome("Maria Clara");
        form.setEmail("Maria@Ifce.Edu.Br");
        form.setSenha("segredo123");

        when(usuarioRepository.existsByEmail("maria@ifce.edu.br")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrarParticipante(form))
                .isInstanceOf(CadastroInvalidoException.class)
                .extracting("campo").isEqualTo("email");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rf04ConcedeERetiraPerfilOrganizador() {
        Usuario usuario = new Usuario("João", "joao@ifce.edu.br", "hash", true);
        usuario.getPerfis().add(new Perfil(UsuarioService.ROLE_PARTICIPANTE));

        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.findByNome(UsuarioService.ROLE_ORGANIZADOR))
                .thenReturn(Optional.of(new Perfil(UsuarioService.ROLE_ORGANIZADOR)));

        service.concederOrganizador(10L);
        assertThat(usuario.possuiPerfil(UsuarioService.ROLE_ORGANIZADOR)).isTrue();

        service.retirarOrganizador(10L);
        assertThat(usuario.possuiPerfil(UsuarioService.ROLE_ORGANIZADOR)).isFalse();
    }
}
