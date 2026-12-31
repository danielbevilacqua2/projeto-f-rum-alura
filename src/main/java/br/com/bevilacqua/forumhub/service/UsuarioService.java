package br.com.bevilacqua.forumhub.service;

import br.com.bevilacqua.forumhub.domain.usuario.AtualizarUsuarioRequest;
import br.com.bevilacqua.forumhub.domain.usuario.Usuario;
import br.com.bevilacqua.forumhub.domain.usuario.UsuarioResponse;
import br.com.bevilacqua.forumhub.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.forumhub.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse consultarPerfil(Usuario usuarioAutenticado) {
        Usuario usuario = buscarPorId(usuarioAutenticado.getId());
        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(Usuario usuarioAutenticado, AtualizarUsuarioRequest request) {
        Usuario usuario = buscarPorId(usuarioAutenticado.getId());

        boolean alterouAlgo = false;
        if (request.nome() != null && !request.nome().isBlank()) {
            usuario.atualizarNome(request.nome());
            alterouAlgo = true;
        }
        if (request.senha() != null && !request.senha().isBlank()) {
            usuario.atualizarSenha(passwordEncoder.encode(request.senha()));
            alterouAlgo = true;
        }
        if (!alterouAlgo) {
            throw new IllegalArgumentException("Informe ao menos um campo (nome ou senha) para atualização.");
        }

        Usuario salvo = usuarioRepository.save(usuario);
        return UsuarioResponse.from(salvo);
    }

    @Transactional
    public void excluirConta(Usuario usuarioAutenticado) {
        Usuario usuario = buscarPorId(usuarioAutenticado.getId());
        usuario.desativar();
        usuarioRepository.save(usuario);
    }

    private Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }
}
