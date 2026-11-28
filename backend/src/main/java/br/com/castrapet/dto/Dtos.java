package br.com.castrapet.dto;

import br.com.castrapet.domain.Especie;
import br.com.castrapet.domain.Perfil;
import br.com.castrapet.domain.Porte;
import br.com.castrapet.domain.Sexo;
import br.com.castrapet.domain.StatusAgendamento;
import br.com.castrapet.validation.Cpf;
import br.com.castrapet.validation.SenhaValida;
import br.com.castrapet.validation.Telefone;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/** Contratos da API (entrada validada no servidor; saída sem dados sensíveis desnecessários). */
public final class Dtos {

    private Dtos() {
    }

    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    // ---------- Entrada ----------

    public record CadastroRequest(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Cpf String cpf,
            @NotBlank @Telefone String telefone,
            @NotBlank @Size(max = 160) @Email(regexp = EMAIL_REGEX) String email,
            @NotBlank @SenhaValida String senha) {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 160) String email,
            @NotBlank @Size(max = 72) String senha) {
    }

    public record CriarUsuarioRequest(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Size(max = 160) @Email(regexp = EMAIL_REGEX) String email,
            @NotBlank @SenhaValida String senha,
            @NotNull Perfil perfil,
            @Telefone String telefone,
            @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9./-]{3,20}$", message = "CRMV inválido") String crmv) {
    }

    public record AlterarAtivoRequest(@NotNull Boolean ativo) {
    }

    public record AgendamentoRequest(
            @NotBlank @Size(max = 80) String petNome,
            @NotNull Especie especie,
            @NotNull Porte porte,
            @NotNull Sexo sexo,
            @NotBlank @Size(max = 40) String idade,
            @NotNull @DecimalMin("0.1") @DecimalMax("120.0") BigDecimal pesoKg,
            @NotNull Boolean vacinacaoEmDia,
            @Size(max = 500) String observacoes,
            @NotNull LocalDate data) {
    }

    public record FinalizarAtendimentoRequest(
            @NotNull @DecimalMin("0.1") @DecimalMax("120.0") BigDecimal pesoKg,
            @NotNull Boolean aptoParaCirurgia,
            @Size(max = 200) String anestesia,
            @Size(max = 500) String medicacao,
            @Size(max = 1000) String intercorrencias,
            @Size(max = 1000) String orientacoesPosOperatorio,
            @Size(max = 1000) String observacoes) {
    }

    // ---------- Saída ----------

    public record UsuarioResponse(Long id, String nome, String email, Perfil perfil, String crmv,
                                  Boolean ativo, Instant criadoEm) {
    }

    public record AtendimentoResponse(Boolean aptoParaCirurgia, BigDecimal pesoKg, String anestesia,
                                      String medicacao, String intercorrencias,
                                      String orientacoesPosOperatorio, String observacoes, Instant realizadoEm) {
    }

    public record AgendamentoResponse(Long id, LocalDate data, StatusAgendamento status,
                                      String petNome, Especie especie, Porte porte, Sexo sexo, String idade,
                                      BigDecimal pesoKg, boolean vacinacaoEmDia, String observacoes,
                                      String tutorNome, String tutorTelefone, Long veterinarioId,
                                      String veterinarioNome, AtendimentoResponse atendimento) {
    }

    public record VagasResponse(LocalDate data, long vagasRestantes, int vagasPorDia) {
    }

    public record ResumoResponse(Map<StatusAgendamento, Long> agendamentosPorStatus, long tutores,
                                 long veterinarios, long administradores, long agendamentosHoje,
                                 int vagasPorDia) {
    }

    public record ErroResponse(String message, Map<String, String> errors) {
    }
}
