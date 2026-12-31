package br.com.bevilacqua.hotelalura.domain.usuario;

public record UsuarioResumo(
        Long id,
        String nome,
        String email,
        Role role
) {
    public static UsuarioResumo from(Usuario usuario) {
        return new UsuarioResumo(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getRole());
    }
}
