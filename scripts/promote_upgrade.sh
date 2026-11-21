#!/system/bin/sh
# 별도 포트 검증 뒤 실행. 봇/듀얼앱 데몬만 교체하고 Python 봇은 재연결시킨다.
set -eu
ROOT=/data/local/tmp/iris-upgrade-20261121
BACKUP="$ROOT/backup"
MODE=${1:-promote}
if [ "$MODE" = promote ]; then
    [ -s "$ROOT/Iris.apk" ]
    [ ! -e "$BACKUP/Iris.apk" ] || { echo 'backup already exists; refusing overwrite'; exit 1; }
    mkdir -p "$BACKUP"
    chmod 700 "$BACKUP"
    cp -p /data/local/tmp/Iris.apk "$BACKUP/Iris.apk"
    cp -p /data/local/tmp/config.json "$BACKUP/config.json"
    cp -p /data/local/tmp/iris-dual/config.json "$BACKUP/dual-config.json"
    cp -p /data/local/tmp/iris-dual/run.sh "$BACKUP/dual-run.sh"
    cp /data/local/tmp/iris.log "$BACKUP/bot.log"
    cp /data/local/tmp/iris-dual/iris.log "$BACKUP/dual.log"
elif [ "$MODE" = rollback ]; then
    [ -s "$BACKUP/Iris.apk" ]
else
    echo 'usage: promote_upgrade.sh [promote|rollback]'; exit 1
fi

PIDS=$(pgrep -f '^app_process / party.qwer.iris.Main$' || true)
[ -n "$PIDS" ] && kill $PIDS
sleep 4
for p in $PIDS; do
    if [ -e "/proc/$p" ]; then
        echo "daemon $p has not stopped; aborting before APK replacement"
        exit 1
    fi
done
if [ "$MODE" = promote ]; then
    cp "$ROOT/Iris.apk" /data/local/tmp/Iris.apk.next
else
    cp "$BACKUP/Iris.apk" /data/local/tmp/Iris.apk.next
    cp "$BACKUP/config.json" /data/local/tmp/config.json
    cp "$BACKUP/dual-config.json" /data/local/tmp/iris-dual/config.json
fi
chmod 644 /data/local/tmp/Iris.apk.next
mv /data/local/tmp/Iris.apk.next /data/local/tmp/Iris.apk
setsid sh -c 'CLASSPATH=/data/local/tmp/Iris.apk exec app_process / party.qwer.iris.Main' >/data/local/tmp/iris.log 2>&1 &
setsid sh /data/local/tmp/iris-dual/run.sh >/data/local/tmp/iris-dual/iris.log 2>&1 &
echo "$MODE started; verify ports 3000/3001"
