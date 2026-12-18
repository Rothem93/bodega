-- Recipiente del que salió cada botella, para la trazabilidad (las anteriores quedan sin él).
alter table botella add column barrica_id bigint;
create index ix_botella_vino on botella (vino_id);
