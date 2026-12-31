#!/usr/bin/env bash
# Perde dados de propósito e recupera pelo backup. Usa um projeto Docker próprio, que é apagado no fim.
set -euo pipefail
cd "$(dirname "$0")/.."
BACKUP_PASTA=$(mktemp -d)
command -v cygpath > /dev/null && BACKUP_PASTA=$(cygpath -m "$BACKUP_PASTA") # Git Bash no Windows
# Nome no limite de 63 caracteres: o PostgreSQL corta o que passa disso, e um sufixo sumiria em silêncio.
DB_NAME=$(printf 'agenda_%056d' 0)
export BACKUP_PASTA DB_NAME DB_PASSWORD='s3nha-$teste!' DOMINIO=localhost DB_USER=agenda MSYS_NO_PATHCONV=1

dc() { docker compose -p agenda-teste-backup -f docker-compose.prod.yml "$@"; }
sql() { dc exec -T db psql -qtA -U agenda -d "$DB_NAME" -v ON_ERROR_STOP=1 -c "$1"; }
no_backup() { dc exec -T backup sh "$@"; }
falhar() { echo "FALHOU: $1" >&2; dc logs backup >&2; exit 1; }
conferir() { [ "$2" = "$3" ] || falhar "$1: esperava '$3', veio '$2'"; echo "ok: $1"; }
limpar() {
    no_backup -c 'rm -f /backups/*' > /dev/null 2>&1 || true
    dc down -v > /dev/null 2>&1 || true
    rm -rf "$BACKUP_PASTA"
}
trap limpar EXIT

dc up -d --wait db backup > /dev/null 2>&1 || falhar "o serviço de backup não ficou saudável"
conferir "faz um backup sozinho ao iniciar" "$(no_backup -c 'ls /backups | grep -c "^agenda-.*\.dump$"')" 1

sql "CREATE EXTENSION unaccent; CREATE TABLE evento (id serial PRIMARY KEY, titulo text); INSERT INTO evento (titulo) VALUES ('Forró'), ('São João')"
no_backup -c 'touch -d "2020-01-01 00:00" /backups/agenda-20200101-000000.dump; touch /backups/anotacao.txt'
sleep 1 # o nome do arquivo tem precisão de segundos
no_backup /scripts/backup.sh agora
conferir "apaga só os backups antigos" "$(no_backup -c 'ls /backups | grep -c -e 20200101 -e anotacao')" 1
conferir "só o dono lê o arquivo" "$(no_backup -c 'ls -l /backups/*.dump | grep -vc "^-rw-------" || true')" 0
conferir "backups ao mesmo tempo não se atrapalham" "$(no_backup -c '
    for i in 1 2 3 4; do sh /scripts/backup.sh agora > /dev/null 2>&1 || echo falhou & done; wait
    for f in /backups/agenda-*.dump; do pg_restore --list "$f" > /dev/null || echo ilegível; done
    ls /backups | grep parcial || true')" ""
arquivo=$(no_backup -c 'ls /backups | grep dump | tail -1')

sql "DELETE FROM evento"
no_backup -c 'head -c 900 "/backups/'"$arquivo"'" > /backups/agenda-ruim.dump'
if no_backup /scripts/restaurar.sh agenda-ruim.dump > /dev/null 2>&1; then falhar "aceitou um arquivo corrompido"; fi
conferir "arquivo corrompido não toca no banco" "$(sql 'SELECT count(*) FROM evento')" 0

dc exec -T -d db psql -U agenda -d "$DB_NAME" -c 'SELECT pg_sleep(8)'
sleep 1
if no_backup /scripts/restaurar.sh "$arquivo" > /dev/null 2>&1; then falhar "restaurou com o banco em uso"; fi
conferir "banco em uso não é trocado" "$(sql 'SELECT count(*) FROM evento')" 0
sleep 8

no_backup /scripts/restaurar.sh "$arquivo"
conferir "recupera os dados perdidos" "$(sql "SELECT string_agg(titulo, ',' ORDER BY id) FROM evento")" "Forró,São João"
conferir "a sequência continua de onde parou" "$(sql "INSERT INTO evento (titulo) VALUES ('Novo') RETURNING id")" 3
conferir "guarda o banco anterior" "$(sql "SELECT count(*) FROM pg_database WHERE datname LIKE 'antes_da_restauracao_%'")" 1
echo "Backup e restauração funcionam."
