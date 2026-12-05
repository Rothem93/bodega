#!/bin/sh
# Copia diaria de PostgreSQL en /backups (volumen ./backups), conservando BACKUP_DIAS días.
set -eu
DIAS="${BACKUP_DIAS:-14}"
while true; do
  FICHERO="/backups/bodega-$(date +%Y%m%d-%H%M%S).sql.gz"
  if pg_dump -h db -U "$POSTGRES_USER" -d "$POSTGRES_DB" | gzip > "$FICHERO.tmp"; then
    mv "$FICHERO.tmp" "$FICHERO"
    echo "Copia creada: $FICHERO"
  else
    rm -f "$FICHERO.tmp"
    echo "ERROR: falló la copia de seguridad" >&2
  fi
  find /backups -name 'bodega-*.sql.gz' -mtime +"$DIAS" -delete
  sleep "${BACKUP_INTERVALO_S:-86400}"
done
