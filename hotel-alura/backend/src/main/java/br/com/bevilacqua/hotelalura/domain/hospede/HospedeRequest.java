package br.com.bevilacqua.hotelalura.domain.hospede;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record HospedeRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
        String nome,

        @NotBlank(message = "Sobrenome é obrigatório")
        @Size(min = 2, max = 100, message = "Sobrenome deve ter entre 2 e 100 caracteres")
        String sobrenome,

        @NotNull(message = "Data de nascimento é obrigatória")
        @Past(message = "Data de nascimento deve estar no passado")
        LocalDate dataNascimento,

        @NotBlank(message = "Nacionalidade é obrigatória")
        @Size(min = 2, max = 80, message = "Nacionalidade deve ter entre 2 e 80 caracteres")
        String nacionalidade,

        @NotBlank(message = "Telefone é obrigatório")
        @Size(min = 8, max = 30, message = "Telefone deve ter entre 8 e 30 caracteres")
        String telefone
) {
}
