package br.com.bevilacqua.hotelalura.service;

import br.com.bevilacqua.hotelalura.domain.usuario.AtualizarStatusUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.CriarUsuarioRequest;
import br.com.bevilacqua.hotelalura.domain.usuario.Usuario;
import br.com.bevilacqua.hotelalura.domain.usuario.UsuarioResponse;
import br.com.bevilacqua.hotelalura.infra.exception.BusinessRuleException;
import br.com.bevilacqua.hotelalura.infra.exception.ConflictException;
import br.com.bevilacqua.hotelalura.infra.exception.ResourceNotFoundException;
import br.com.bevilacqua.hotelalura.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAllByOrderByNomeAsc()
                .stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    @Transactional
    public UsuarioResponse criar(CriarUsuarioRequest request) {
        String emailNormalizado = Usuario.normalizarEmail(request.email());
        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new ConflictException("Já existe um usuário cadastrado com este e-mail.");
        }

        String senhaHash = passwordEncoder.encode(request.senha());
        Usuario usuario = new Usuario(request.nome(), emailNormalizado, senhaHash, request.role());
        Usuario salvo = usuarioRepository.save(usuario);
        return UsuarioResponse.from(salvo);
    }

    @Transactional
    public UsuarioResponse alterarStatus(Long id, AtualizarStatusUsuarioRequest request, Usuario gerenteAutenticado) {
        if (gerenteAutenticado != null && gerenteAutenticado.getId().equals(id) && Boolean.FALSE.equals(request.ativo())) {
            throw new BusinessRuleException("Não é permitido desativar a própria conta de gerente.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        usuario.alterarStatus(request.ativo());
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }
}
