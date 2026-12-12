#!/usr/bin/env bash
# Compiles the generated PL/SQL of every example in a real Oracle database (Oracle Database Free in Docker)
# and calls the calculator packages, SOAP 1.1 and 1.2, against a mock SOAP server running on this machine.
#
#   scripts/oracle-it.sh
#
# Needs Docker and Python 3. The first run downloads the Oracle image (about 2 GB).
set -euo pipefail
cd "$(dirname "$0")/.."

IMAGE='gvenzl/oracle-free:23.26.4-faststart@sha256:fbcb151fb81c13e6182ccaaa86443da3a623c0998a70c45ca043a75817cd18ef'
NAME=w2p-oracle
PDB=FREEPDB1
APP=w2p
APP_PW=w2p_pw_1
SYS_PW=sys_pw_1
MOCK_PORT=8080
LOG_DIR="${LOG_DIR:-target/oracle-it}"
mkdir -p "$LOG_DIR"

mock_pid=''
cleanup() {
  status=$?
  docker logs "$NAME" >"$LOG_DIR/oracle.log" 2>&1 || true
  docker rm -f "$NAME" >/dev/null 2>&1 || true
  [ -n "$mock_pid" ] && kill "$mock_pid" 2>/dev/null || true
  if [ "$status" -ne 0 ]; then
    echo "--- mock SOAP server log (tail) ---"; tail -n 40 "$LOG_DIR/mock.log" 2>/dev/null || true
    echo "--- oracle container log (tail) ---"; tail -n 40 "$LOG_DIR/oracle.log" 2>/dev/null || true
  fi
  exit "$status"
}
trap cleanup EXIT

echo "== starting the mock SOAP server on :$MOCK_PORT"
python3 it/oracle/mock_soap.py "$MOCK_PORT" 2>"$LOG_DIR/mock.log" &
mock_pid=$!

echo "== starting Oracle Database Free"
docker rm -f "$NAME" >/dev/null 2>&1 || true
docker run -d --name "$NAME" --network host \
  -e ORACLE_PASSWORD="$SYS_PW" -e APP_USER="$APP" -e APP_USER_PASSWORD="$APP_PW" \
  -v "$PWD:/work:ro" "$IMAGE" >/dev/null

for i in $(seq 1 120); do
  if docker logs "$NAME" 2>&1 | grep -q 'DATABASE IS READY TO USE'; then ready=1; break; fi
  sleep 5
done
[ "${ready:-0}" = 1 ] || { echo "Oracle did not become ready in 10 minutes" >&2; exit 1; }
echo "== database ready"

echo "== allowing $APP to call 127.0.0.1:$MOCK_PORT (network ACL)"
docker exec -i "$NAME" sqlplus -s -L / as sysdba <<SQL
WHENEVER SQLERROR EXIT FAILURE
ALTER SESSION SET CONTAINER=$PDB;
BEGIN
  DBMS_NETWORK_ACL_ADMIN.APPEND_HOST_ACE(
    host => '127.0.0.1', lower_port => $MOCK_PORT, upper_port => $MOCK_PORT,
    ace => xs\$ace_type(privilege_list => xs\$name_list('connect'),
                        principal_name => UPPER('$APP'), principal_type => xs_acl.ptype_db));
END;
/
SQL

sqlapp() { docker exec -i "$NAME" sqlplus -s -L "$APP/$APP_PW@//localhost:1521/$PDB" "$@"; }

echo "== compiling the generated packages"
for dir in calculator calculator-soap12 bookstore weather-rpc contacts-asmx; do
  for f in examples/$dir/generated/*_spc.sql; do
    echo "   $f"; sqlapp "@/work/$f"
    echo "   ${f%_spc.sql}.sql"; sqlapp "@/work/${f%_spc.sql}.sql"
  done
done
sqlapp @/work/it/oracle/no-errors.sql

echo "== calling the generated clients"
sqlapp @/work/it/oracle/calculator.sql
sqlapp @/work/it/oracle/calculator-soap12.sql
sqlapp @/work/it/oracle/bookstore.sql
sqlapp @/work/it/oracle/contacts.sql
echo "== all checks passed"
