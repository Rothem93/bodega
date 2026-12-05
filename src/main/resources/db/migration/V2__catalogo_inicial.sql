-- Tipos base del catálogo, para no empezar con los desplegables vacíos. Se pueden editar o borrar desde
-- /api/catalogo/tipos-*; no hay datos de negocio que dependan de estos nombres. Sin ids explícitos para no
-- desajustar las secuencias de identidad.

insert into tipo_uva (nombre) values
    ('Tempranillo'), ('Garnacha'), ('Monastrell'), ('Mencía'), ('Bobal'), ('Graciano'),
    ('Cabernet Sauvignon'), ('Merlot'), ('Syrah'),
    ('Albariño'), ('Verdejo'), ('Godello'), ('Viura'), ('Airén'), ('Chardonnay');

insert into tipo_vino (nombre) values
    ('Tinto'), ('Blanco'), ('Rosado'), ('Espumoso'), ('Dulce'), ('Generoso');

insert into tipo_barrica (nombre) values
    ('Roble francés'), ('Roble americano'), ('Roble centroeuropeo'), ('Acacia');

insert into tipo_corcho (nombre) values
    ('Natural'), ('Colmatado'), ('Aglomerado'), ('Técnico'), ('Sintético'), ('Tapón de rosca');

insert into tipo_canula (nombre) values
    ('Estaño'), ('Complejo'), ('Termorretráctil');

insert into tipo_etiqueta (nombre) values
    ('Papel engomado'), ('Autoadhesiva'), ('Serigrafía');

insert into tipo_producto_enologico (nombre) values
    ('Sulfuroso'), ('Levaduras'), ('Nutrientes'), ('Clarificantes'), ('Taninos'), ('Ácido tartárico');

insert into tipo_material_auxiliar (nombre) values
    ('Cajas'), ('Separadores'), ('Palés'), ('Filtros'), ('Productos de limpieza');
