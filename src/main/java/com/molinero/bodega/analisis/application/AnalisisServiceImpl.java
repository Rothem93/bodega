package com.molinero.bodega.analisis.application;

import com.molinero.bodega.analisis.AnalisisRequest;
import com.molinero.bodega.analisis.AnalisisResponse;
import com.molinero.bodega.analisis.AnalisisService;
import com.molinero.bodega.analisis.FueraDeRango;
import com.molinero.bodega.analisis.ParametroAnalisis;
import com.molinero.bodega.analisis.RangoAnalisisRequest;
import com.molinero.bodega.analisis.RangoAnalisisResponse;
import com.molinero.bodega.analisis.domain.Analisis;
import com.molinero.bodega.analisis.domain.RangoAnalisis;
import com.molinero.bodega.analisis.infrastructure.persistence.AnalisisRepository;
import com.molinero.bodega.analisis.infrastructure.persistence.RangoAnalisisRepository;
import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.tarea.TareaService;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalisisServiceImpl implements AnalisisService {

    private static final String USUARIO_SISTEMA = "sistema";

    private final AnalisisRepository analisisRepository;
    private final RangoAnalisisRepository rangoRepository;
    private final BarricaService barricaService;
    private final VinoService vinoService;
    private final TareaService tareaService;
    private final CatalogoService catalogoService;

    @Override
    public Page<AnalisisResponse> buscar(Long barricaId, Long vinoId, LocalDate desde, LocalDate hasta,
                                         Pageable pageable) {
        Specification<Analisis> filtro = (raiz, consulta, cb) -> {
            var condiciones = new ArrayList<Predicate>();
            if (barricaId != null) condiciones.add(cb.equal(raiz.get("barricaId"), barricaId));
            if (vinoId != null) condiciones.add(cb.equal(raiz.get("vinoId"), vinoId));
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fecha"), desde));
            if (hasta != null) condiciones.add(cb.lessThanOrEqualTo(raiz.get("fecha"), hasta));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        var orden = pageable.getSort().isSorted() ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
        var mapeo = nuevoMapeo();
        return analisisRepository.findAll(filtro, orden).map(mapeo::respuesta);
    }

    @Override
    public AnalisisResponse findById(Long id) {
        return nuevoMapeo().respuesta(entity(id));
    }

    @Override
    @Transactional
    public AnalisisResponse crear(AnalisisRequest request) {
        var barrica = barricaService.findById(request.barricaId());
        if (barrica.vinoId() == null) {
            throw new IllegalStateException("'%s' no tiene vino que analizar".formatted(barrica.nombre()));
        }
        var analisis = new Analisis();
        analisis.setBarricaId(barrica.id());
        analisis.setVinoId(barrica.vinoId());
        analisis.setUsuario(usuarioActual());
        copiar(request, analisis);
        analisis = analisisRepository.saveAndFlush(analisis);
        if (request.tareaId() != null) {
            tareaService.completarControl(request.tareaId(), barrica.id(), "Análisis #" + analisis.getId());
            analisis.setTareaId(request.tareaId());
        }
        return nuevoMapeo().respuesta(analisis);
    }

    @Override
    @Transactional
    public AnalisisResponse actualizar(Long id, AnalisisRequest request) {
        var analisis = entity(id);
        if (!analisis.getBarricaId().equals(request.barricaId())) {
            throw new IllegalStateException("El recipiente de un análisis no se cambia: bórralo y regístralo de nuevo");
        }
        copiar(request, analisis);
        return nuevoMapeo().respuesta(analisisRepository.saveAndFlush(analisis));
    }

    @Override
    @Transactional
    public void borrar(Long id) {
        analisisRepository.delete(entity(id));
    }

    @Override
    public List<AnalisisResponse> ultimosFueraDeRango() {
        var mapeo = nuevoMapeo();
        var resultado = new ArrayList<AnalisisResponse>();
        for (var analisis : analisisRepository.findUltimoDeCadaBarrica()) {
            // Solo cuenta si el recipiente sigue teniendo el vino analizado: vaciado o con otro vino, ya no aplica.
            var barrica = barrica(analisis.getBarricaId());
            if (barrica == null || !Objects.equals(barrica.vinoId(), analisis.getVinoId())) continue;
            var respuesta = mapeo.respuesta(analisis);
            if (!respuesta.fueraDeRango().isEmpty()) resultado.add(respuesta);
        }
        resultado.sort(Comparator.comparing(AnalisisResponse::fecha).reversed());
        return resultado;
    }

    @Override
    public List<RangoAnalisisResponse> rangos() {
        return rangoRepository.findAll(Sort.by("parametro", "id")).stream().map(AnalisisServiceImpl::respuesta)
                .toList();
    }

    @Override
    @Transactional
    public RangoAnalisisResponse crearRango(RangoAnalisisRequest request) {
        return respuesta(rangoRepository.save(copiar(request, new RangoAnalisis(), null)));
    }

    @Override
    @Transactional
    public RangoAnalisisResponse actualizarRango(Long id, RangoAnalisisRequest request) {
        var rango = rangoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Rango de análisis no encontrado: " + id));
        return respuesta(rangoRepository.save(copiar(request, rango, id)));
    }

    @Override
    @Transactional
    public void borrarRango(Long id) {
        if (!rangoRepository.existsById(id)) {
            throw new EntityNotFoundException("Rango de análisis no encontrado: " + id);
        }
        rangoRepository.deleteById(id);
    }

    private RangoAnalisis copiar(RangoAnalisisRequest request, RangoAnalisis rango, Long id) {
        if (request.minimo() == null && request.maximo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el mínimo, el máximo o los dos");
        }
        if (request.minimo() != null && request.maximo() != null && request.minimo().compareTo(request.maximo()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El mínimo no puede ser mayor que el máximo");
        }
        catalogoService.comprobarExiste(TipoCatalogo.VINO, request.tipoVinoId());
        var repetido = rangoRepository.findAll().stream().anyMatch(r -> !r.getId().equals(id)
                && r.getParametro() == request.parametro() && Objects.equals(r.getTipoVinoId(), request.tipoVinoId()));
        if (repetido) {
            throw new IllegalStateException("Ya hay un rango de %s para ese tipo de vino"
                    .formatted(request.parametro().nombre()));
        }
        rango.setTipoVinoId(request.tipoVinoId());
        rango.setParametro(request.parametro());
        rango.setMinimo(request.minimo());
        rango.setMaximo(request.maximo());
        return rango;
    }

    private static void copiar(AnalisisRequest request, Analisis analisis) {
        analisis.setFecha(request.fecha());
        analisis.setOrigen(request.origen());
        analisis.setLaboratorio(vacioANulo(request.laboratorio()));
        analisis.setObservaciones(vacioANulo(request.observaciones()));
        analisis.getValores().clear();
        analisis.getValores().putAll(request.valores());
    }

    private Analisis entity(Long id) {
        return analisisRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Análisis no encontrado: " + id));
    }

    private BarricaResponse barrica(Long id) {
        try {
            return barricaService.findById(id);
        } catch (EntityNotFoundException e) {
            return null;
        }
    }

    private Mapeo nuevoMapeo() {
        return new Mapeo(rangoRepository.findAll());
    }

    private static RangoAnalisisResponse respuesta(RangoAnalisis r) {
        return new RangoAnalisisResponse(r.getId(), r.getTipoVinoId(), r.getParametro(), r.getMinimo(), r.getMaximo());
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private static String usuarioActual() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken) {
            return USUARIO_SISTEMA;
        }
        var nombre = autenticacion.getName();
        return nombre.length() > 100 ? nombre.substring(0, 100) : nombre;
    }

    /**
     * Pasa análisis a respuesta comparando con los rangos: el del tipo del vino si lo hay y, si no, el general.
     * Guarda el tipo de cada vino para no leerlo una vez por análisis en un listado.
     */
    private final class Mapeo {

        private final List<RangoAnalisis> rangos;
        private final Map<Long, Long> tipoPorVino = new HashMap<>();

        private Mapeo(List<RangoAnalisis> rangos) {
            this.rangos = rangos;
        }

        AnalisisResponse respuesta(Analisis a) {
            var valores = new EnumMap<ParametroAnalisis, BigDecimal>(ParametroAnalisis.class);
            valores.putAll(a.getValores());
            var tipoVino = tipoVino(a.getVinoId());
            var fuera = new ArrayList<FueraDeRango>();
            valores.forEach((parametro, valor) -> {
                var rango = rango(parametro, tipoVino);
                if (rango == null) return;
                var bajo = rango.getMinimo() != null && valor.compareTo(rango.getMinimo()) < 0;
                var alto = rango.getMaximo() != null && valor.compareTo(rango.getMaximo()) > 0;
                if (bajo || alto) fuera.add(new FueraDeRango(parametro, valor, rango.getMinimo(), rango.getMaximo()));
            });
            return new AnalisisResponse(a.getId(), a.getBarricaId(), a.getVinoId(), a.getFecha(), a.getOrigen(),
                    a.getLaboratorio(), a.getTareaId(), a.getObservaciones(), a.getUsuario(), valores, fuera);
        }

        private RangoAnalisis rango(ParametroAnalisis parametro, Long tipoVino) {
            RangoAnalisis general = null;
            for (var r : rangos) {
                if (r.getParametro() != parametro) continue;
                if (r.getTipoVinoId() == null) general = r;
                else if (r.getTipoVinoId().equals(tipoVino)) return r;
            }
            return general;
        }

        private Long tipoVino(Long vinoId) {
            if (vinoId == null) return null;
            return tipoPorVino.computeIfAbsent(vinoId, id -> {
                try {
                    return vinoService.findById(id).tipoVinoId();
                } catch (EntityNotFoundException e) {
                    return null;
                }
            });
        }
    }
}
