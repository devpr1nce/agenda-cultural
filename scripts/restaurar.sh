#!/bin/sh
# Restaura um backup. O passo a passo está em docs/documentacao-tecnica.md, na seção "Backup".
#   restaurar.sh agenda-20270101-030000.dump
# O banco atual não é apagado: ele é renomeado e continua no servidor.
set -eu
arquivo="/backups/$(basename "${1:?informe o arquivo do backup}")"
[ -f "$arquivo" ] || { echo "Não encontrei $arquivo" >&2; exit 1; }

atual="$PGDATABASE"
# Nomes curtos, sem usar o do banco atual: o PostgreSQL corta nomes em 63 caracteres,
# e "nome-longo_sufixo" poderia virar o próprio banco atual.
momento=$(date +%Y%m%d_%H%M%S)
novo="restaurando_$momento"
antigo="antes_da_restauracao_$momento"
export PGDATABASE=postgres # não dá para renomear um banco estando conectado nele

# Restaura à parte. Se o arquivo estiver ruim, o banco atual nem é tocado.
# Se o nome já existir, createdb falha e o script para aqui. Os dropdb abaixo só apagam o que ele criou.
createdb "$novo"
if ! pg_restore --exit-on-error --single-transaction --no-owner --dbname="$novo" "$arquivo"; then
    dropdb "$novo"
    echo "ERRO: a restauração falhou. O banco atual não foi alterado." >&2
    exit 1
fi

# As duas trocas valem juntas ou nenhuma vale.
if ! psql --quiet --single-transaction --set ON_ERROR_STOP=1 \
        --set atual="$atual" --set novo="$novo" --set antigo="$antigo" <<'SQL'
ALTER DATABASE :"atual" RENAME TO :"antigo";
ALTER DATABASE :"novo" RENAME TO :"atual";
SQL
then
    dropdb "$novo"
    echo "ERRO: o banco está em uso. Pare a aplicação e tente de novo. Nada foi alterado." >&2
    exit 1
fi
echo "Restaurado: $(basename "$arquivo"). O banco anterior ficou guardado como $antigo."
