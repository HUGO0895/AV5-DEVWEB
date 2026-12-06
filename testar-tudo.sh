#!/usr/bin/env bash
# Testes de ponta a ponta do automanager (8080) e dos 5 micro-servicos (8081 a 8085).
# Pre-requisito: tudo no ar (./subir-tudo.sh) com o banco recem-iniciado (dados de exemplo do README).
# Uso: ./testar-tudo.sh      (no Windows, rode no Git Bash)

AM=http://localhost:8080
declare -A PORTA=( [clientes]=8081 [funcionarios]=8082 [catalogo]=8083 [vendas]=8084 [veiculos]=8085 )
RECURSOS=(clientes funcionarios catalogo vendas veiculos)
OK=0; FALHA=0

verde() { printf '\033[32m%s\033[0m' "$1"; }
verm()  { printf '\033[31m%s\033[0m' "$1"; }

# chamar METODO URL TOKEN [CORPO_JSON]  ->  preenche CODE e BODY
chamar() {
  local metodo=$1 url=$2 token=$3 corpo=$4 args=(-s -m 30 -X "$1" -w '\n%{http_code}')
  [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
  [ -n "$corpo" ] && args+=(-H 'Content-Type: application/json' -d "$corpo")
  RESP=$(curl "${args[@]}" "$url")
  CODE=${RESP##*$'\n'}
  BODY=${RESP%$'\n'*}
}

# teste "descricao" STATUS_ESPERADO URL TOKEN [trecho que deve aparecer] [!trecho que NAO pode aparecer] ...
teste() {
  local desc=$1 esperado=$2 url=$3 token=$4; shift 4
  chamar GET "$url" "$token"
  local erros=""
  [ "$CODE" != "$esperado" ] && erros="status $CODE (esperado $esperado)"
  for t in "$@"; do
    if [[ $t == '!'* ]]; then
      [[ $BODY == *"${t:1}"* ]] && erros="$erros; não deveria conter: ${t:1}"
    else
      [[ $BODY == *"$t"* ]] || erros="$erros; faltou: $t"
    fi
  done
  if [ -z "$erros" ]; then OK=$((OK+1)); echo "  $(verde PASSOU)  $desc"
  else FALHA=$((FALHA+1)); echo "  $(verm FALHOU)  $desc -> $erros"; echo "           corpo: ${BODY:0:200}"; fi
}

login() { # usuario -> token
  chamar POST "$AM/login" "" "{\"nomeUsuario\":\"$1\",\"senha\":\"123456\"}"
  echo "$BODY" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'
}

echo "== 0. Servicos no ar"
for nome in automanager "${RECURSOS[@]}"; do
  p=8080; [ "$nome" != automanager ] && p=${PORTA[$nome]}
  code=$(curl -s -o /dev/null -m 10 -w '%{http_code}' "http://localhost:$p/")
  if [ "$code" = 000 ]; then echo "  $(verm FALHOU)  $nome (porta $p) fora do ar. Rode ./subir-tudo.sh e aguarde."; exit 1; fi
  echo "  $(verde PASSOU)  $nome responde na porta $p"
done

echo "== 1. Login no automanager"
chamar POST "$AM/login" "" '{"nomeUsuario":"dompedroadmin","senha":"123456"}'
[ "$CODE" = 200 ] && [[ $BODY == *'"token"'* ]] && { OK=$((OK+1)); echo "  $(verde PASSOU)  login do administrador devolve token"; } || { FALHA=$((FALHA+1)); echo "  $(verm FALHOU)  login do administrador ($CODE)"; }
chamar POST "$AM/login" "" '{"nomeUsuario":"dompedroadmin","senha":"errada"}'
[ "$CODE" = 401 ] && { OK=$((OK+1)); echo "  $(verde PASSOU)  senha errada -> 401"; } || { FALHA=$((FALHA+1)); echo "  $(verm FALHOU)  senha errada deveria dar 401 (deu $CODE)"; }

ADMIN=$(login dompedroadmin); GERENTE=$(login dompedrogerente)
VENDEDOR=$(login dompedrofuncionario); CLIENTE=$(login dompedrocliente)
if [ -z "$ADMIN" ] || [ -z "$GERENTE" ] || [ -z "$VENDEDOR" ] || [ -z "$CLIENTE" ]; then
  echo "  $(verm FALHOU)  nao consegui os 4 tokens. O banco foi reiniciado? (dados de exemplo do README)"; exit 1; fi

echo "== 2. Seguranca: cada micro-servico barra quem nao pode"
for r in "${RECURSOS[@]}"; do
  u="http://localhost:${PORTA[$r]}/empresas/1/$r"; [ "$r" = vendas ] && u="$u?inicio=2000-01-01&fim=2099-12-31"
  teste "$r: sem token -> 401" 401 "$u" ""
  teste "$r: token inválido -> 401" 401 "$u" "abc.def.ghi"
  teste "$r: VENDEDOR -> 403" 403 "$u" "$VENDEDOR"
  teste "$r: CLIENTE -> 403" 403 "$u" "$CLIENTE"
done

echo "== 3. Administrador: dados da empresa 1"
teste "clientes: 1 cliente, com documento e nome da empresa" 200 "http://localhost:8081/empresas/1/clientes" "$ADMIN" \
  '"quantidade":1' 'dompedrocliente' '12584698533' 'Car service toyota ltda' '!FORNECEDOR'
teste "funcionarios: 3 (admin, gerente, vendedor), sem fornecedor" 200 "http://localhost:8082/empresas/1/funcionarios" "$ADMIN" \
  '"quantidade":3' 'ADMINISTRADOR' 'GERENTE' 'VENDEDOR' '856473819229' '!FORNECEDOR' '!"CLIENTE"'
teste "catalogo: 3 servicos e a mercadoria" 200 "http://localhost:8083/empresas/1/catalogo" "$ADMIN" \
  'Troca de rodas' 'Alinhamento de rodas' 'Balanceamento de rodas' 'Roda de liga leve'
teste "veiculos: 1 veiculo atendido" 200 "http://localhost:8085/empresas/1/veiculos" "$ADMIN" \
  '"quantidade":1' 'ABC-0000' 'corolla-cross'

echo "== 4. Vendas por periodo"
HOJE=$(date +%F)
teste "periodo amplo: 2 vendas e totais certos (servicos 180, mercadorias 600, geral 780)" 200 \
  "http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2099-12-31" "$ADMIN" \
  '"quantidadeVendas":2' '"totalServicos":180.0' '"totalMercadorias":600.0' '"totalGeral":780.0' '1234698745' '1234698749'
teste "fim inclusivo: inicio=fim=hoje ($HOJE) pega as 2 vendas" 200 \
  "http://localhost:8084/empresas/1/vendas?inicio=$HOJE&fim=$HOJE" "$ADMIN" '"quantidadeVendas":2'
teste "periodo antigo: 0 vendas" 200 \
  "http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2000-12-31" "$ADMIN" '"quantidadeVendas":0' '"totalGeral":0.0'
teste "sem datas -> 400" 400 "http://localhost:8084/empresas/1/vendas" "$ADMIN"
teste "so inicio -> 400" 400 "http://localhost:8084/empresas/1/vendas?inicio=2026-01-01" "$ADMIN"
teste "formato de data errado -> 400" 400 "http://localhost:8084/empresas/1/vendas?inicio=01/01/2026&fim=31/12/2026" "$ADMIN"
teste "fim antes do inicio -> 400" 400 "http://localhost:8084/empresas/1/vendas?inicio=2026-12-31&fim=2026-01-01" "$ADMIN"

echo "== 5. Empresa inexistente"
for r in "${RECURSOS[@]}"; do
  u="http://localhost:${PORTA[$r]}/empresas/999/$r"; [ "$r" = vendas ] && u="$u?inicio=2000-01-01&fim=2099-12-31"
  teste "$r: empresa 999 (admin) -> 404" 404 "$u" "$ADMIN"
done

echo "== 6. Cria a empresa 2 (vazia) para testar o isolamento entre lojas"
chamar POST "$AM/empresas" "$ADMIN" '{"razaoSocial":"Loja Volkswagen teste ltda","nomeFantasia":"VW teste"}'
E2=""
if [ "$CODE" != 201 ]; then echo "  $(verm FALHOU)  nao criou a empresa 2 ($CODE): $BODY"; FALHA=$((FALHA+1))
else
  echo "  $(verde PASSOU)  empresa criada"; OK=$((OK+1))
  # id da empresa criada = maior empresaId da listagem do administrador
  chamar GET "http://localhost:8081/relatorios/clientes" "$ADMIN"
  E2=$(echo "$BODY" | grep -o '"empresaId":[0-9]*' | sed 's/"empresaId"://' | sort -n | tail -1)
fi

if [ -n "$E2" ]; then
  echo "== 7. Administrador enxerga as duas lojas"
  teste "empresa 2 sem clientes (quantidade 0)" 200 "http://localhost:8081/empresas/$E2/clientes" "$ADMIN" '"quantidade":0' 'Loja Volkswagen teste ltda'
  teste "empresa 2 sem veiculos atendidos" 200 "http://localhost:8085/empresas/$E2/veiculos" "$ADMIN" '"quantidade":0'
  for r in clientes funcionarios catalogo veiculos; do
    teste "/relatorios/$r (admin) traz as empresas 1 e $E2" 200 "http://localhost:${PORTA[$r]}/relatorios/$r" "$ADMIN" '"empresaId":1' "\"empresaId\":$E2"
  done
  teste "/relatorios/vendas (admin) traz as empresas 1 e $E2" 200 \
    "http://localhost:8084/relatorios/vendas?inicio=2000-01-01&fim=2099-12-31" "$ADMIN" '"empresaId":1' "\"empresaId\":$E2"

  echo "== 8. Gerente (da empresa 1): so a propria loja"
  teste "gerente le a propria empresa (clientes)" 200 "http://localhost:8081/empresas/1/clientes" "$GERENTE" '"quantidade":1' '!razaoSocial'
  teste "gerente: funcionarios que ele pode ler (sem o administrador)" 200 "http://localhost:8082/empresas/1/funcionarios" "$GERENTE" '"quantidade":2' '!ADMINISTRADOR'
  teste "gerente: catalogo da propria empresa" 200 "http://localhost:8083/empresas/1/catalogo" "$GERENTE" 'Troca de rodas'
  teste "gerente: vendas da propria empresa" 200 "http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2099-12-31" "$GERENTE" '"quantidadeVendas":2'
  teste "gerente: veiculos da propria empresa" 200 "http://localhost:8085/empresas/1/veiculos" "$GERENTE" 'ABC-0000'
  for r in "${RECURSOS[@]}"; do
    u="http://localhost:${PORTA[$r]}/empresas/$E2/$r"; [ "$r" = vendas ] && u="$u?inicio=2000-01-01&fim=2099-12-31"
    teste "gerente em outra empresa ($r, empresa $E2) -> 403" 403 "$u" "$GERENTE"
  done
  teste "gerente em /relatorios/clientes recebe so a empresa dele" 200 "http://localhost:8081/relatorios/clientes" "$GERENTE" '"empresaId":1' "!\"empresaId\":$E2"
fi

echo
echo "Resultado: $(verde "$OK passaram"), $( [ $FALHA -eq 0 ] && echo "0 falharam" || verm "$FALHA falharam")"
[ $FALHA -eq 0 ]
