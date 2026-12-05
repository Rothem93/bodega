package com.molinero.bodega.material_auxiliar;

import com.molinero.bodega.material_auxiliar.domain.MaterialAuxiliar;

public record MaterialAuxiliarResponse(
        Long id,
        String nombre,
        Integer cantidad,
        Integer umbralWarning,
        Long tipoMaterialAuxiliarId,
        String codigoBarras,
        Long version
) {

    public static MaterialAuxiliarResponse from(MaterialAuxiliar m) {
        return new MaterialAuxiliarResponse(
                m.getId(), m.getNombre(), m.getCantidad(), m.getUmbralWarning(),
                m.getTipoMaterialAuxiliarId(), m.getCodigoBarras(), m.getVersion());
    }
}
