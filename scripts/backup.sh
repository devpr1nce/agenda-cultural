#!/bin/sh
# Backup do banco. Roda no serviço "backup" do docker-compose.prod.yml.
#   backup.sh         fica rodando e faz um backup a cada 24 horas
#   backup.sh agora   faz um backup e termina
set -eu
umask 077 # o arquivo tem e-mails e hashes de senha: só o dono lê
PASTA=/backups
DIAS=${BACKUP_DIAS:-14}

fazer() {
    # Um por vez: o backup manual pode coincidir com o diário. A trava some sozinha se o processo morrer.
    exec 9> /tmp/backup.trava
    flock 9
    rm -f "$PASTA"/agenda-*.parcial # sobra de uma interrupção
    final="$PASTA/agenda-$(date +%Y%m%d-%H%M%S).dump"
    parcial="$final.parcial"
    # Só ganha o nome final depois de completo e legível: um arquivo .dump nunca está pela metade.
    if pg_dump --format=custom --file="$parcial" && pg_restore --list "$parcial" > /dev/null \
            && mv "$parcial" "$final"; then
        echo "Backup pronto: $(basename "$final") ($(du -h "$final" | cut -f1))"
        # A limpeza só acontece depois de um backup bom. Se eles começarem a falhar, os antigos ficam.
        find "$PASTA" -maxdepth 1 -name 'agenda-*.dump' -mtime "+$DIAS" -delete
    else
        rm -f "$parcial"
        echo "ERRO: o backup falhou" >&2
        exec 9>&-
        return 1
    fi
    exec 9>&-
}

if [ "${1:-}" = agora ]; then
    fazer
    exit
fi

while true; do
    # Olha a idade do último arquivo em vez de contar 24 horas: reiniciar o servidor não atrasa nem repete o backup.
    if [ -z "$(find "$PASTA" -maxdepth 1 -name 'agenda-*.dump' -mmin -1440)" ]; then
        fazer || true # tenta de novo na próxima volta
    fi
    sleep 600
done
