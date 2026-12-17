-- Productos enológicos: stock con decimales en la unidad de cada ficha (g, kg, ml, l o unidades).
-- SET DATA TYPE vale en H2 y en PostgreSQL.
alter table producto_enologico alter column cantidad set data type numeric(12,3);
alter table producto_enologico alter column umbral_warning set data type numeric(12,3);
alter table producto_enologico add column unidad varchar(20) default 'UNIDAD' not null;

-- Tratamientos: qué producto, cuánto y con qué dosis se añadió a cada recipiente.
alter table operacion_bodega add column producto_enologico_id bigint;
alter table operacion_bodega add column cantidad_producto numeric(12,3);
alter table operacion_bodega add column dosis numeric(12,3);

create index ix_operacion_bodega_producto on operacion_bodega (producto_enologico_id);
