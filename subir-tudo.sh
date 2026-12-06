#!/usr/bin/env bash
# Sobe o automanager (8080) e os 5 micro-servicos (8081 a 8085). Ctrl+C derruba todos.
BASE="$(cd "$(dirname "$0")" && pwd)"
RAIZ=""
for d in atvv-autobots-microservico-spring atviv-autobots-microservico-spring; do
  [ -d "$BASE/$d/automanager" ] && RAIZ="$BASE/$d" && break
done
[ -z "$RAIZ" ] && { echo "Nao achei a pasta atvv-autobots-microservico-spring ao lado deste script."; exit 1; }
PROJETOS=(automanager api-clientes api-funcionarios api-catalogo api-vendas api-veiculos)
mkdir -p "$RAIZ/logs"
PIDS=()
trap 'echo; echo "Encerrando..."; kill "${PIDS[@]}" 2>/dev/null; wait 2>/dev/null; exit 0' INT TERM

for p in "${PROJETOS[@]}"; do
  echo "Subindo $p (log em logs/$p.log)"
  (cd "$RAIZ/$p" && exec ./mvnw -q spring-boot:run > "$RAIZ/logs/$p.log" 2>&1) &
  PIDS+=($!)
  # o automanager precisa estar de pe antes dos demais
  if [ "$p" = "automanager" ]; then
    until curl -s -o /dev/null http://localhost:8080/login; do sleep 2; done
    echo "automanager no ar (8080)"
  fi
done
echo "Tudo iniciado: 8080 automanager | 8081 clientes | 8082 funcionarios | 8083 catalogo | 8084 vendas | 8085 veiculos"
wait
