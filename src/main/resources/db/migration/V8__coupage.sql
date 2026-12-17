-- Coupage: una operación saca vino de varios recipientes (operacion_origen) y forma un vino cuya composición
-- (de qué vinos y cuántos litros de cada uno) se guarda en vino_composicion.
create table operacion_origen (
    operacion_id bigint not null,
    orden integer not null,
    barrica_id bigint not null,
    litros numeric(12,3) not null,
    primary key (operacion_id, orden),
    constraint fk_operacion_origen_operacion foreign key (operacion_id) references operacion_bodega (id)
);

create index ix_operacion_origen_barrica on operacion_origen (barrica_id);

create table vino_composicion (
    vino_id bigint not null,
    vino_origen_id bigint not null,
    litros numeric(12,3) not null,
    primary key (vino_id, vino_origen_id),
    constraint fk_vino_composicion_vino foreign key (vino_id) references vino (id),
    constraint fk_vino_composicion_origen foreign key (vino_origen_id) references vino (id)
);
