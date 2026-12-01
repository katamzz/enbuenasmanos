-- =====================================================================
--  En Buenas Manos · V3 · Protección de las tablas en Supabase
--  Supabase publica automáticamente las tablas del esquema public en su API REST.
--  Con RLS activo y sin políticas, esa API no puede leer ni escribir nada:
--  solo la aplicación (que se conecta como dueña de las tablas) accede a los datos.
-- =====================================================================
alter table usuarios           enable row level security;
alter table adultos_mayores    enable row level security;
alter table medicamentos       enable row level security;
alter table cuidadores         enable row level security;
alter table documentos         enable row level security;
alter table movimientos        enable row level security;
alter table turnos             enable row level security;
alter table bitacora_entradas  enable row level security;
