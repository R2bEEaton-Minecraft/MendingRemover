# Shared helpers for the boot scripts (sourced). RCON is used to run commands and to stop the server cleanly.
RCON_PORT=25611
RCON_PW=mrtest
JAVA25="C:/Program Files/Eclipse Adoptium/jdk-25.0.0.36-hotspot/bin/java"

write_server_props() {
  cat > "$1/server.properties" <<EOP
server-port=25601
online-mode=false
level-name=world
motd=MendingRemover test
spawn-protection=0
max-tick-time=-1
enable-rcon=true
rcon.port=$RCON_PORT
rcon.password=$RCON_PW
${EXTRA_PROPS:-}
EOP
  echo "eula=true" > "$1/eula.txt"
}

# rcon <command...>  -> prints responses
rcon() { "$JAVA25" "$ROOT/scripts/Rcon.java" "$RCON_PORT" "$RCON_PW" "$@"; }

# wait_done <logfile> <pid> : wait until 'Done (' appears in the log or the process dies
wait_done() {
  for i in $(seq 1 180); do
    sleep 2
    kill -0 "$2" 2>/dev/null || return 1
    grep -q 'Done (' "$1" 2>/dev/null && { sleep 2; return 0; }
  done
  return 1
}

# stop_server <pid> : stop through RCON, wait, kill as a last resort
stop_server() {
  rcon stop >/dev/null 2>&1
  for i in $(seq 1 30); do kill -0 "$1" 2>/dev/null || return 0; sleep 2; done
  echo "server did not stop, killing"; kill "$1"
}
