-- Un nombre por tipo en cada catálogo. El servicio ya lo comprueba sin distinguir mayúsculas; esta restricción
-- cubre dos altas simultáneas (DataIntegrityViolationException, 409).
alter table tipo_uva add constraint uk_tipo_uva_nombre unique (nombre);
alter table tipo_vino add constraint uk_tipo_vino_nombre unique (nombre);
alter table tipo_barrica add constraint uk_tipo_barrica_nombre unique (nombre);
alter table tipo_corcho add constraint uk_tipo_corcho_nombre unique (nombre);
alter table tipo_canula add constraint uk_tipo_canula_nombre unique (nombre);
alter table tipo_etiqueta add constraint uk_tipo_etiqueta_nombre unique (nombre);
alter table tipo_producto_enologico add constraint uk_tipo_producto_enologico_nombre unique (nombre);
alter table tipo_material_auxiliar add constraint uk_tipo_material_auxiliar_nombre unique (nombre);
