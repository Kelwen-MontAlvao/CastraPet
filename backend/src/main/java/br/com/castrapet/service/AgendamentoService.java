package br.com.castrapet.service;

import br.com.castrapet.config.AppProperties;
import br.com.castrapet.domain.Agendamento;
import br.com.castrapet.domain.Atendimento;
import br.com.castrapet.domain.Pet;
import br.com.castrapet.domain.Perfil;
import br.com.castrapet.domain.StatusAgendamento;
import br.com.castrapet.domain.Usuario;
import br.com.castrapet.dto.Dtos.AgendamentoRequest;
import br.com.castrapet.dto.Dtos.AgendamentoResponse;
import br.com.castrapet.dto.Dtos.AtendimentoResponse;
import br.com.castrapet.dto.Dtos.FinalizarAtendimentoRequest;
import br.com.castrapet.dto.Dtos.ResumoResponse;
import br.com.castrapet.dto.Dtos.VagasResponse;
import br.com.castrapet.repository.AgendamentoRepository;
import br.com.castrapet.repository.AgendamentoSpecs;
import br.com.castrapet.repository.AtendimentoRepository;
import br.com.castrapet.repository.PetRepository;
import br.com.castrapet.repository.UsuarioRepository;
import br.com.castrapet.security.CryptoService;
import br.com.castrapet.web.NegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AgendamentoService {

    private static final Set<StatusAgendamento> ABERTOS =
            Set.of(StatusAgendamento.AGENDADO, StatusAgendamento.EM_ATENDIMENTO);

    private final AgendamentoRepository agendamentos;
    private final AtendimentoRepository atendimentos;
    private final PetRepository pets;
    private final UsuarioRepository usuarios;
    private final CryptoService crypto;
    private final AppProperties props;
    private final Clock clock;

    public AgendamentoService(AgendamentoRepository agendamentos, AtendimentoRepository atendimentos,
                              PetRepository pets, UsuarioRepository usuarios, CryptoService crypto,
                              AppProperties props, Clock clock) {
        this.agendamentos = agendamentos;
        this.atendimentos = atendimentos;
        this.pets = pets;
        this.usuarios = usuarios;
        this.crypto = crypto;
        this.props = props;
        this.clock = clock;
    }

    // ---------------- Tutor ----------------

    @Transactional
    public AgendamentoResponse criar(Long tutorId, AgendamentoRequest req) {
        validarData(req.data());
        // serializa agendamentos da mesma data para respeitar o limite de vagas
        agendamentos.travarData(req.data().toEpochDay());
        if (vagasRestantes(req.data()) <= 0) {
            throw new NegocioException(HttpStatus.CONFLICT, "Não há vagas para a data escolhida.",
                    Map.of("data", "Data sem vagas disponíveis"));
        }

        Usuario tutor = usuarios.getReferenceById(tutorId);
        String nome = req.petNome().trim();
        String observacoes = req.observacoes() == null || req.observacoes().isBlank() ? null : req.observacoes().trim();

        Pet pet = pets.findByTutorIdAndNomeIgnoreCaseAndEspecie(tutorId, nome, req.especie())
                .map(existente -> {
                    existente.atualizar(req.porte(), req.sexo(), req.idade().trim(), req.pesoKg(),
                            req.vacinacaoEmDia(), observacoes);
                    return existente;
                })
                .orElseGet(() -> pets.save(new Pet(tutor, nome, req.especie(), req.porte(), req.sexo(),
                        req.idade().trim(), req.pesoKg(), req.vacinacaoEmDia(), observacoes)));

        if (agendamentos.existsByPetIdAndStatusIn(pet.getId(), ABERTOS)) {
            throw new NegocioException(HttpStatus.CONFLICT, "Este pet já possui um agendamento em aberto.");
        }
        Agendamento ag = agendamentos.save(new Agendamento(pet, req.data()));
        return paraResposta(ag, null, false);
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarDoTutor(Long tutorId) {
        List<Agendamento> lista = agendamentos.findByPetTutorIdOrderByDataAgendamentoDescIdDesc(tutorId);
        Map<Long, Atendimento> porAgendamento = atendimentosDe(lista);
        return lista.stream()
                .map(a -> paraResposta(a, porAgendamento.get(a.getId()), false))
                .toList();
    }

    @Transactional
    public AgendamentoResponse cancelar(Long tutorId, Long id) {
        Agendamento ag = buscar(id);
        // resposta 404 (e não 403) para não revelar a existência de agendamentos de outros tutores
        if (!ag.getPet().getTutor().getId().equals(tutorId)) {
            throw naoEncontrado();
        }
        if (ag.getStatus() != StatusAgendamento.AGENDADO) {
            throw new NegocioException(HttpStatus.CONFLICT,
                    "Só é possível cancelar agendamentos que ainda não iniciaram o atendimento.");
        }
        ag.cancelar();
        return paraResposta(ag, null, false);
    }

    @Transactional(readOnly = true)
    public VagasResponse vagas(LocalDate data) {
        return new VagasResponse(data, Math.max(0, vagasRestantes(data)), props.vagasPorDia());
    }

    // ---------------- Veterinário ----------------

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> fila(LocalDate data, StatusAgendamento status) {
        List<Agendamento> lista = agendamentos.findAll(AgendamentoSpecs.filtrar(data, status),
                org.springframework.data.domain.Sort.by("dataAgendamento", "id"));
        Map<Long, Atendimento> porAgendamento = atendimentosDe(lista);
        return lista.stream().map(a -> paraResposta(a, porAgendamento.get(a.getId()), true)).toList();
    }

    @Transactional
    public AgendamentoResponse iniciar(Long vetId, Long id) {
        Agendamento ag = buscar(id);
        if (ag.getStatus() != StatusAgendamento.AGENDADO) {
            throw new NegocioException(HttpStatus.CONFLICT, "Este agendamento não está aguardando atendimento.");
        }
        ag.iniciar(usuarios.getReferenceById(vetId));
        agendamentos.flush(); // dispara o controle otimista se outro veterinário iniciou ao mesmo tempo
        return paraResposta(buscar(id), null, true);
    }

    @Transactional
    public AgendamentoResponse finalizar(Long vetId, Long id, FinalizarAtendimentoRequest req) {
        Agendamento ag = buscar(id);
        if (ag.getStatus() != StatusAgendamento.EM_ATENDIMENTO) {
            throw new NegocioException(HttpStatus.CONFLICT, "O atendimento ainda não foi iniciado ou já foi encerrado.");
        }
        if (ag.getVeterinario() == null || !ag.getVeterinario().getId().equals(vetId)) {
            throw new NegocioException(HttpStatus.FORBIDDEN, "Este atendimento está com outro veterinário.");
        }
        boolean apto = Boolean.TRUE.equals(req.aptoParaCirurgia());
        Atendimento at = atendimentos.save(new Atendimento(ag, ag.getVeterinario(), req.pesoKg(), apto,
                vazioParaNulo(req.anestesia()), vazioParaNulo(req.medicacao()),
                vazioParaNulo(req.intercorrencias()), vazioParaNulo(req.orientacoesPosOperatorio()),
                vazioParaNulo(req.observacoes())));
        ag.getPet().setPesoKg(req.pesoKg());
        ag.finalizar(apto);
        agendamentos.flush();
        return paraResposta(ag, at, true);
    }

    // ---------------- Administrador ----------------

    @Transactional(readOnly = true)
    public ResumoResponse resumo() {
        Map<StatusAgendamento, Long> porStatus = new EnumMap<>(StatusAgendamento.class);
        for (StatusAgendamento s : StatusAgendamento.values()) {
            porStatus.put(s, 0L);
        }
        for (Object[] linha : agendamentos.contarPorStatus()) {
            porStatus.put((StatusAgendamento) linha[0], (Long) linha[1]);
        }
        long hoje = agendamentos.countByDataAgendamentoAndStatusNot(LocalDate.now(clock), StatusAgendamento.CANCELADO);
        return new ResumoResponse(porStatus, usuarios.countByPerfil(Perfil.TUTOR),
                usuarios.countByPerfil(Perfil.VETERINARIO), usuarios.countByPerfil(Perfil.ADMIN),
                hoje, props.vagasPorDia());
    }

    // ---------------- Internos ----------------

    private void validarData(LocalDate data) {
        LocalDate hoje = LocalDate.now(clock);
        if (data.isBefore(hoje)) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "Verifique os campos informados.",
                    Map.of("data", "A data não pode estar no passado"));
        }
        if (data.isAfter(hoje.plusDays(props.antecedenciaMaximaDias()))) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "Verifique os campos informados.",
                    Map.of("data", "Data muito distante. Escolha uma data dentro dos próximos "
                            + props.antecedenciaMaximaDias() + " dias"));
        }
        if (data.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "Verifique os campos informados.",
                    Map.of("data", "Não há atendimento aos domingos"));
        }
    }

    private long vagasRestantes(LocalDate data) {
        return props.vagasPorDia()
                - agendamentos.countByDataAgendamentoAndStatusNot(data, StatusAgendamento.CANCELADO);
    }

    private Agendamento buscar(Long id) {
        return agendamentos.findWithDetalhesById(id).orElseThrow(AgendamentoService::naoEncontrado);
    }

    private static NegocioException naoEncontrado() {
        return new NegocioException(HttpStatus.NOT_FOUND, "Agendamento não encontrado.");
    }

    private Map<Long, Atendimento> atendimentosDe(List<Agendamento> lista) {
        List<Long> ids = lista.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.CONCLUIDO || a.getStatus() == StatusAgendamento.NAO_APTO)
                .map(Agendamento::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return atendimentos.buscarPorAgendamentos(ids).stream()
                .collect(Collectors.toMap(at -> at.getAgendamento().getId(), Function.identity()));
    }

    /** Dados do tutor (telefone) só são expostos ao veterinário; o tutor vê apenas os próprios dados. */
    private AgendamentoResponse paraResposta(Agendamento a, Atendimento at, boolean paraVeterinario) {
        Pet p = a.getPet();
        String telefone = paraVeterinario ? crypto.decrypt(p.getTutor().getTelefone()) : null;
        String tutorNome = paraVeterinario ? p.getTutor().getNome() : null;
        String vetNome = a.getVeterinario() == null ? null : a.getVeterinario().getNome();
        AtendimentoResponse ar = at == null ? null : new AtendimentoResponse(at.isAptoParaCirurgia(), at.getPesoKg(),
                at.getAnestesia(), at.getMedicacao(), at.getIntercorrencias(), at.getOrientacoesPosOperatorio(),
                at.getObservacoes(), at.getRealizadoEm());
        return new AgendamentoResponse(a.getId(), a.getDataAgendamento(), a.getStatus(), p.getNome(), p.getEspecie(),
                p.getPorte(), p.getSexo(), p.getIdade(), p.getPesoKg(), p.isVacinacaoEmDia(), p.getObservacoes(),
                tutorNome, telefone, a.getVeterinario() == null ? null : a.getVeterinario().getId(), vetNome, ar);
    }

    private static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
