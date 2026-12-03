package br.edu.imepac.clinicalapi.agendamento.support;

import br.edu.imepac.clinicalapi.agendamento.entities.AgendaMedico;
import br.edu.imepac.clinicalapi.agendamento.entities.Agendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.BloqueioAgenda;
import br.edu.imepac.clinicalapi.agendamento.entities.ComposicaoPreco;
import br.edu.imepac.clinicalapi.agendamento.entities.ItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import br.edu.imepac.clinicalapi.agendamento.repositories.AgendaMedicoRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.AgendamentoRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.BloqueioAgendaRepository;
import br.edu.imepac.clinicalapi.agendamento.repositories.ItemAgendamentoRepository;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

// repositórios falsos que guardam tudo em memória, pra testar as regras sem subir Spring nem banco.
// cada repositório é um Proxy que repassa a chamada pro método de mesmo nome da classe de memória.
// as consultas (@Query) foram reescritas aqui em Java e fazem a mesma conta das consultas reais
public class RepositoriosEmMemoria {

    private final AtomicLong sequencia = new AtomicLong(0);

    private final Agendas agendas = new Agendas();
    private final Bloqueios bloqueios = new Bloqueios(agendas);
    private final Agendamentos agendamentos = new Agendamentos();
    private final Itens itens = new Itens(agendamentos);

    public final AgendaMedicoRepository agendaRepository = proxy(AgendaMedicoRepository.class, agendas);
    public final BloqueioAgendaRepository bloqueioRepository = proxy(BloqueioAgendaRepository.class, bloqueios);
    public final AgendamentoRepository agendamentoRepository = proxy(AgendamentoRepository.class, agendamentos);
    public final ItemAgendamentoRepository itemRepository = proxy(ItemAgendamentoRepository.class, itens);

    private Long novoId(Long atual) {
        return atual == null ? sequencia.incrementAndGet() : atual;
    }

    private static <R> R proxy(Class<R> tipo, Object memoria) {
        Object p = Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] {tipo}, (proxy, metodo, args) -> {
            if (metodo.getDeclaringClass() == Object.class) {
                switch (metodo.getName()) {
                    case "hashCode": return System.identityHashCode(proxy);
                    case "equals": return proxy == args[0];
                    default: return "repositorio em memoria de " + tipo.getSimpleName();
                }
            }
            for (Method m : memoria.getClass().getMethods()) {
                if (m.getName().equals(metodo.getName()) && m.getParameterCount() == metodo.getParameterCount()) {
                    m.setAccessible(true);
                    try {
                        return m.invoke(memoria, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                }
            }
            throw new UnsupportedOperationException(tipo.getSimpleName() + "." + metodo.getName() + " não foi implementado no teste");
        });
        return tipo.cast(p);
    }

    // ------------------------------------------------------------ base

    public abstract class Memoria<T> {
        protected final Map<Long, T> dados = new LinkedHashMap<>();

        protected abstract Long id(T entidade);

        protected abstract void atribuirIds(T entidade);

        @SuppressWarnings("unchecked")
        public Object save(Object entidade) {
            T e = (T) entidade;
            atribuirIds(e);
            dados.put(id(e), e);
            return e;
        }

        public Object saveAndFlush(Object entidade) {
            return save(entidade);
        }

        public Optional<T> findById(Object id) {
            return Optional.ofNullable(dados.get(id));
        }

        public List<T> findAll() {
            return new ArrayList<>(dados.values());
        }

        // no banco de verdade o flush grava os filhos novos e gera os ids. aqui a gente só atribui os ids
        public void flush() {
            dados.values().forEach(this::atribuirIds);
        }
    }

    // ------------------------------------------------------------ agenda

    public class Agendas extends Memoria<AgendaMedico> {
        protected Long id(AgendaMedico a) {
            return a.getId();
        }

        protected void atribuirIds(AgendaMedico a) {
            a.setId(novoId(a.getId()));
            a.getBloqueios().forEach(b -> b.setId(novoId(b.getId())));
        }

        public Optional<AgendaMedico> findByMedicoId(Long medicoId) {
            return dados.values().stream().filter(a -> a.getMedicoId().equals(medicoId)).findFirst();
        }

        public boolean existsByMedicoId(Long medicoId) {
            return findByMedicoId(medicoId).isPresent();
        }

        public Optional<AgendaMedico> buscarPorMedicoParaAtualizar(Long medicoId) {
            return findByMedicoId(medicoId);
        }

        public Optional<AgendaMedico> buscarParaAtualizar(Long id) {
            return findById(id);
        }
    }

    public class Bloqueios extends Memoria<BloqueioAgenda> {
        private final Agendas agendas;

        Bloqueios(Agendas agendas) {
            this.agendas = agendas;
        }

        protected Long id(BloqueioAgenda b) {
            return b.getId();
        }

        protected void atribuirIds(BloqueioAgenda b) {
            b.setId(novoId(b.getId()));
        }

        public long contarSobrepostos(Long agendaId, LocalDateTime inicio, LocalDateTime fim) {
            return agendas.findById(agendaId).get().getBloqueios().stream()
                    .filter(b -> b.getInicio().isBefore(fim) && b.getFim().isAfter(inicio))
                    .count();
        }
    }

    // ------------------------------------------------------- agendamento

    public class Agendamentos extends Memoria<Agendamento> {
        protected Long id(Agendamento a) {
            return a.getId();
        }

        protected void atribuirIds(Agendamento a) {
            a.setId(novoId(a.getId()));
            a.getHistorico().forEach(h -> h.setId(novoId(h.getId())));
            for (ItemAgendamento item : a.getItens()) {
                item.setId(novoId(item.getId()));
                ComposicaoPreco preco = item.getComposicaoPreco();
                if (preco != null) {
                    preco.setId(novoId(preco.getId()));
                    preco.getInsumosPrevistos().forEach(i -> i.setId(novoId(i.getId())));
                }
            }
        }

        public List<Agendamento> findAllByOrderByCriadoEmDesc() {
            return findAll();
        }

        public List<Agendamento> findByPacienteIdOrderByCriadoEmDesc(Long pacienteId) {
            return findAll().stream().filter(a -> a.getPacienteId().equals(pacienteId)).toList();
        }

        public List<Agendamento> findByStatusOrderByCriadoEmDesc(StatusAgendamento status) {
            return findAll().stream().filter(a -> a.getStatus() == status).toList();
        }

        public List<Agendamento> buscarPorMedico(Long medicoId) {
            return findAll().stream()
                    .filter(a -> a.getItens().stream().anyMatch(i -> i.getMedicoId().equals(medicoId)))
                    .toList();
        }
    }

    public class Itens extends Memoria<ItemAgendamento> {
        private final Agendamentos agendamentos;

        Itens(Agendamentos agendamentos) {
            this.agendamentos = agendamentos;
        }

        protected Long id(ItemAgendamento i) {
            return i.getId();
        }

        protected void atribuirIds(ItemAgendamento i) {
            i.setId(novoId(i.getId()));
        }

        // os itens ficam dentro dos agendamentos, então a busca olha lá
        @Override
        public Optional<ItemAgendamento> findById(Object id) {
            return agendamentos.findAll().stream()
                    .flatMap(a -> a.getItens().stream())
                    .filter(i -> i.getId().equals(id))
                    .findFirst();
        }

        public long contarConflitos(Long medicoId, LocalDateTime inicio, LocalDateTime fim,
                                    Long ignorarId, StatusItemAgendamento cancelado) {
            return agendamentos.findAll().stream()
                    .flatMap(a -> a.getItens().stream())
                    .filter(i -> i.getMedicoId().equals(medicoId)
                            && i.getStatus() != cancelado
                            && !i.getId().equals(ignorarId)
                            && i.getInicio().isBefore(fim)
                            && i.getFim().isAfter(inicio))
                    .count();
        }

        public List<ItemAgendamento> buscarOcupados(Long medicoId, LocalDateTime inicio, LocalDateTime fim,
                                                    StatusItemAgendamento cancelado) {
            return agendamentos.findAll().stream()
                    .flatMap(a -> a.getItens().stream())
                    .filter(i -> i.getMedicoId().equals(medicoId)
                            && i.getStatus() != cancelado
                            && i.getInicio().isBefore(fim)
                            && i.getFim().isAfter(inicio))
                    .sorted(Comparator.comparing(ItemAgendamento::getInicio))
                    .toList();
        }
    }
}
