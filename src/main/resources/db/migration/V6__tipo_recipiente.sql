-- Depósitos y tinas además de barricas, en la misma tabla: todo lo que hace una barrica (llenar, vaciar, stock,
-- código, tareas, embotellado) vale igual para ellos. Las fichas existentes son barricas.

alter table barrica add column tipo_recipiente varchar(20) default 'BARRICA' not null;
