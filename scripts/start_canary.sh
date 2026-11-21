#!/system/bin/sh
set -eu
ROOT=/data/local/tmp/iris-upgrade-20261121
mkdir -p "$ROOT/bot" "$ROOT/dual"
chmod 700 "$ROOT" "$ROOT/bot" "$ROOT/dual"
sed 's/"botHttpPort":3000/"botHttpPort":3100/' /data/local/tmp/config.json > "$ROOT/bot/config.json"
sed 's/"botHttpPort":3001/"botHttpPort":3101/' /data/local/tmp/iris-dual/config.json > "$ROOT/dual/config.json"
export CLASSPATH="$ROOT/Iris.apk"
export IRIS_CONFIG_PATH="$ROOT/bot/config.json"
export IRIS_HOST=127.0.0.1
export IRIS_WORK_DIR="$ROOT/bot/work"
export IRIS_MEDIA_DIR="$ROOT/bot/media"
app_process / party.qwer.iris.Main --check-settings
setsid app_process / party.qwer.iris.Main 3100 > "$ROOT/bot/iris.log" 2>&1 &
echo $! > "$ROOT/bot/pid"
export IRIS_CONFIG_PATH="$ROOT/dual/config.json"
export IRIS_WORK_DIR="$ROOT/dual/work"
export IRIS_MEDIA_DIR="$ROOT/dual/media"
export KAKAOTALK_APP_UID=97 IRIS_TARGET_USER=97
app_process / party.qwer.iris.Main --check-settings
setsid app_process / party.qwer.iris.Main 3101 > "$ROOT/dual/iris.log" 2>&1 &
echo $! > "$ROOT/dual/pid"
echo 'canary processes started on loopback 3100/3101'
