package com.molinero.bodega.tarea.application;

import com.molinero.bodega.tarea.TareaRequest;
import com.molinero.bodega.tarea.TareaRequestValida;
import com.molinero.bodega.tarea.TipoTarea;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Valida los campos obligatorios según el tipo de tarea. No comprueba que los IDs existan: eso necesita los servicios
 * de otros módulos y se hace al crear la tarea (barrica y vino) o al ejecutarla (materiales del embotellado).
 */
public class TareaRequestValidator implements ConstraintValidator<TareaRequestValida, TareaRequest> {

    @Override
    public boolean isValid(TareaRequest request, ConstraintValidatorContext context) {
        if (request == null || request.tipo() == null) {
            return true; // el @NotNull de tipo ya informa de ese error
        }

        // Los mensajes solo llevan el nombre del enum, nunca texto del usuario: son seguros como plantilla.
        var errores = new ArrayList<Error>();
        for (var campo : camposQueFaltan(request)) {
            errores.add(new Error(campo, "es obligatorio en tareas de tipo " + request.tipo().name()));
        }
        for (var campo : camposQueNoAplican(request)) {
            errores.add(new Error(campo, "no se usa en tareas de tipo " + request.tipo().name()));
        }

        if (errores.isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        errores.forEach(e -> context.buildConstraintViolationWithTemplate(e.mensaje())
                .addPropertyNode(e.campo())
                .addConstraintViolation());
        return false;
    }

    private record Error(String campo, String mensaje) {
    }

    private static List<String> camposQueFaltan(TareaRequest r) {
        var faltan = new ArrayList<String>();
        switch (r.tipo()) {
            case VACIADO, LIMPIADO, QUIMICOS_CONTROLES -> requerir(faltan, "barricaId", r.barricaId());
            case LLENADO -> {
                requerir(faltan, "barricaId", r.barricaId());
                requerir(faltan, "vinoId", r.vinoId());
            }
            case TRASIEGO -> {
                requerir(faltan, "barricaId", r.barricaId());
                requerir(faltan, "barricaDestinoId", r.barricaDestinoId());
            }
            case EMBOTELLADO -> {
                requerir(faltan, "barricaId", r.barricaId());
                requerir(faltan, "vinoId", r.vinoId());
                requerir(faltan, "cantidadBotellas", r.cantidadBotellas());
                requerir(faltan, "corchoId", r.corchoId());
                requerir(faltan, "canulaId", r.canulaId());
                requerir(faltan, "etiquetaDelanteraId", r.etiquetaDelanteraId());
                requerir(faltan, "etiquetaTraseraId", r.etiquetaTraseraId());
            }
        }
        return faltan;
    }

    /**
     * Las magnitudes de un tipo enviadas en otro casi siempre son un error del cliente (por ejemplo, litros en un
     * embotellado pensando que son botellas). Se rechazan en vez de ignorarlas en silencio.
     */
    private static List<String> camposQueNoAplican(TareaRequest r) {
        var sobran = new ArrayList<String>();
        if (r.tipo() != TipoTarea.LLENADO && r.tipo() != TipoTarea.TRASIEGO) {
            prohibir(sobran, "litros", r.litros());
        }
        if (r.tipo() != TipoTarea.TRASIEGO) {
            prohibir(sobran, "barricaDestinoId", r.barricaDestinoId());
        }
        if (r.tipo() != TipoTarea.LLENADO && r.tipo() != TipoTarea.EMBOTELLADO) {
            prohibir(sobran, "vinoId", r.vinoId());
        }
        if (r.tipo() != TipoTarea.EMBOTELLADO) {
            prohibir(sobran, "cantidadBotellas", r.cantidadBotellas());
            prohibir(sobran, "litrosPorBotella", r.litrosPorBotella());
        }
        return sobran;
    }

    private static void requerir(List<String> faltan, String campo, Object valor) {
        if (valor == null) {
            faltan.add(campo);
        }
    }

    private static void prohibir(List<String> sobran, String campo, Object valor) {
        if (valor != null) {
            sobran.add(campo);
        }
    }
}
