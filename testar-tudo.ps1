# Testes de ponta a ponta do automanager (8080) e dos 5 micro-servicos (8081 a 8085).
# Pre-requisito: tudo no ar (subir-tudo.bat) com o banco recem-iniciado (dados de exemplo do README).
# Normalmente voce roda pelo testar-tudo.bat, que chama este arquivo.

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$AM = 'http://localhost:8080'
$PORTA = @{ clientes = 8081; funcionarios = 8082; catalogo = 8083; vendas = 8084; veiculos = 8085 }
$RECURSOS = @('clientes', 'funcionarios', 'catalogo', 'vendas', 'veiculos')
$script:OK = 0
$script:FALHA = 0
$script:CODE = ''
$script:BODY = ''

function Passou($texto) { $script:OK++; Write-Host '  PASSOU ' -ForegroundColor Green -NoNewline; Write-Host " $texto" }
function Falhou($texto) { $script:FALHA++; Write-Host '  FALHOU ' -ForegroundColor Red -NoNewline; Write-Host " $texto" }

# Chamar METODO URL TOKEN CORPO  ->  preenche $script:CODE e $script:BODY
function Chamar($metodo, $url, $token, $corpo) {
    $a = @('-s', '-m', '30', '-X', $metodo, '-w', "`n%{http_code}")
    if ($token) { $a += @('-H', "Authorization: Bearer $token") }
    $tmp = $null
    if ($corpo) {
        $tmp = [IO.Path]::GetTempFileName()
        [IO.File]::WriteAllText($tmp, $corpo, (New-Object Text.UTF8Encoding $false))
        $a += @('-H', 'Content-Type: application/json', '--data-binary', "@$tmp")
    }
    $saida = (& curl.exe @a $url) -join "`n"
    if ($tmp) { Remove-Item $tmp -ErrorAction SilentlyContinue }
    $i = $saida.LastIndexOf("`n")
    if ($i -lt 0) { $script:CODE = '000'; $script:BODY = ''; return }
    $script:CODE = $saida.Substring($i + 1).Trim()
    $script:BODY = $saida.Substring(0, $i)
}

# Teste descricao STATUS URL TOKEN @(trechos); "!trecho" = NAO pode aparecer
function Teste($desc, $esperado, $url, $token, [string[]]$contem = @()) {
    Chamar 'GET' $url $token $null
    $erros = ''
    if ($script:CODE -ne "$esperado") { $erros = "status $($script:CODE) (esperado $esperado)" }
    foreach ($t in $contem) {
        if ($t.StartsWith('!')) {
            if ($script:BODY.Contains($t.Substring(1))) { $erros += "; nao deveria conter: $($t.Substring(1))" }
        }
        elseif (-not $script:BODY.Contains($t)) { $erros += "; faltou: $t" }
    }
    if ($erros -eq '') { Passou $desc }
    else {
        Falhou "$desc -> $erros"
        $trecho = $script:BODY; if ($trecho.Length -gt 200) { $trecho = $trecho.Substring(0, 200) }
        Write-Host "           corpo: $trecho"
    }
}

function Login($usuario) {
    Chamar 'POST' "$AM/login" '' ('{"nomeUsuario":"' + $usuario + '","senha":"123456"}')
    if ($script:BODY -match '"token":"([^"]*)"') { return $Matches[1] }
    return ''
}

Write-Host '== 0. Servicos no ar'
$todos = @([pscustomobject]@{ Nome = 'automanager'; Porta = 8080 })
foreach ($r in $RECURSOS) { $todos += [pscustomobject]@{ Nome = $r; Porta = $PORTA[$r] } }
foreach ($s in $todos) {
    $codigo = (& curl.exe -s -o NUL -m 10 -w '%{http_code}' "http://localhost:$($s.Porta)/")
    if ($codigo -eq '000') {
        Write-Host '  FALHOU ' -ForegroundColor Red -NoNewline
        Write-Host " $($s.Nome) (porta $($s.Porta)) fora do ar. Rode subir-tudo.bat e aguarde."
        exit 1
    }
    Passou "$($s.Nome) responde na porta $($s.Porta)"
}

Write-Host '== 1. Login no automanager'
Chamar 'POST' "$AM/login" '' '{"nomeUsuario":"dompedroadmin","senha":"123456"}'
if ($script:CODE -eq '200' -and $script:BODY.Contains('"token"')) { Passou 'login do administrador devolve token' } else { Falhou "login do administrador ($($script:CODE))" }
Chamar 'POST' "$AM/login" '' '{"nomeUsuario":"dompedroadmin","senha":"errada"}'
if ($script:CODE -eq '401') { Passou 'senha errada -> 401' } else { Falhou "senha errada deveria dar 401 (deu $($script:CODE))" }

$ADMIN = Login 'dompedroadmin'
$GERENTE = Login 'dompedrogerente'
$VENDEDOR = Login 'dompedrofuncionario'
$CLIENTE = Login 'dompedrocliente'
if (-not ($ADMIN -and $GERENTE -and $VENDEDOR -and $CLIENTE)) {
    Write-Host '  FALHOU  nao consegui os 4 tokens. O banco foi reiniciado? (dados de exemplo do README)' -ForegroundColor Red
    exit 1
}

Write-Host '== 2. Seguranca: cada micro-servico barra quem nao pode'
foreach ($r in $RECURSOS) {
    $u = "http://localhost:$($PORTA[$r])/empresas/1/$r"
    if ($r -eq 'vendas') { $u += '?inicio=2000-01-01&fim=2099-12-31' }
    Teste "${r}: sem token -> 401" 401 $u ''
    Teste "${r}: token invalido -> 401" 401 $u 'abc.def.ghi'
    Teste "${r}: VENDEDOR -> 403" 403 $u $VENDEDOR
    Teste "${r}: CLIENTE -> 403" 403 $u $CLIENTE
}

Write-Host '== 3. Administrador: dados da empresa 1'
Teste 'clientes: 1 cliente, com documento e nome da empresa' 200 'http://localhost:8081/empresas/1/clientes' $ADMIN @('"quantidade":1', 'dompedrocliente', '12584698533', 'Car service toyota ltda', '!FORNECEDOR')
Teste 'funcionarios: 3 (admin, gerente, vendedor), sem fornecedor' 200 'http://localhost:8082/empresas/1/funcionarios' $ADMIN @('"quantidade":3', 'ADMINISTRADOR', 'GERENTE', 'VENDEDOR', '856473819229', '!FORNECEDOR', '!"CLIENTE"')
Teste 'catalogo: 3 servicos e a mercadoria' 200 'http://localhost:8083/empresas/1/catalogo' $ADMIN @('Troca de rodas', 'Alinhamento de rodas', 'Balanceamento de rodas', 'Roda de liga leve')
Teste 'veiculos: 1 veiculo atendido' 200 'http://localhost:8085/empresas/1/veiculos' $ADMIN @('"quantidade":1', 'ABC-0000', 'corolla-cross')

Write-Host '== 4. Vendas por periodo'
$HOJE = Get-Date -Format 'yyyy-MM-dd'
Teste 'periodo amplo: 2 vendas e totais certos (servicos 180, mercadorias 600, geral 780)' 200 'http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2099-12-31' $ADMIN @('"quantidadeVendas":2', '"totalServicos":180.0', '"totalMercadorias":600.0', '"totalGeral":780.0', '1234698745', '1234698749')
Teste "fim inclusivo: inicio=fim=hoje ($HOJE) pega as 2 vendas" 200 "http://localhost:8084/empresas/1/vendas?inicio=$HOJE&fim=$HOJE" $ADMIN @('"quantidadeVendas":2')
Teste 'periodo antigo: 0 vendas' 200 'http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2000-12-31' $ADMIN @('"quantidadeVendas":0', '"totalGeral":0.0')
Teste 'sem datas -> 400' 400 'http://localhost:8084/empresas/1/vendas' $ADMIN
Teste 'so inicio -> 400' 400 'http://localhost:8084/empresas/1/vendas?inicio=2026-01-01' $ADMIN
Teste 'formato de data errado -> 400' 400 'http://localhost:8084/empresas/1/vendas?inicio=01/01/2026&fim=31/12/2026' $ADMIN
Teste 'fim antes do inicio -> 400' 400 'http://localhost:8084/empresas/1/vendas?inicio=2026-12-31&fim=2026-01-01' $ADMIN

Write-Host '== 5. Empresa inexistente'
foreach ($r in $RECURSOS) {
    $u = "http://localhost:$($PORTA[$r])/empresas/999/$r"
    if ($r -eq 'vendas') { $u += '?inicio=2000-01-01&fim=2099-12-31' }
    Teste "${r}: empresa 999 (admin) -> 404" 404 $u $ADMIN
}

Write-Host '== 6. Cria a empresa 2 (vazia) para testar o isolamento entre lojas'
Chamar 'POST' "$AM/empresas" $ADMIN '{"razaoSocial":"Loja Volkswagen teste ltda","nomeFantasia":"VW teste"}'
$E2 = ''
if ($script:CODE -ne '201') { Falhou "nao criou a empresa 2 ($($script:CODE)): $($script:BODY)" }
else {
    Passou 'empresa criada'
    # id da empresa criada = maior empresaId da listagem do administrador
    Chamar 'GET' 'http://localhost:8081/relatorios/clientes' $ADMIN $null
    $ids = [regex]::Matches($script:BODY, '"empresaId":(\d+)') | ForEach-Object { [int]$_.Groups[1].Value }
    $E2 = ($ids | Measure-Object -Maximum).Maximum
}

if ($E2) {
    Write-Host '== 7. Administrador enxerga as duas lojas'
    Teste 'empresa 2 sem clientes (quantidade 0)' 200 "http://localhost:8081/empresas/$E2/clientes" $ADMIN @('"quantidade":0', 'Loja Volkswagen teste ltda')
    Teste 'empresa 2 sem veiculos atendidos' 200 "http://localhost:8085/empresas/$E2/veiculos" $ADMIN @('"quantidade":0')
    foreach ($r in @('clientes', 'funcionarios', 'catalogo', 'veiculos')) {
        Teste "/relatorios/$r (admin) traz as empresas 1 e $E2" 200 "http://localhost:$($PORTA[$r])/relatorios/$r" $ADMIN @('"empresaId":1', ('"empresaId":' + $E2))
    }
    Teste "/relatorios/vendas (admin) traz as empresas 1 e $E2" 200 'http://localhost:8084/relatorios/vendas?inicio=2000-01-01&fim=2099-12-31' $ADMIN @('"empresaId":1', ('"empresaId":' + $E2))

    Write-Host '== 8. Gerente (da empresa 1): so a propria loja'
    Teste 'gerente le a propria empresa (clientes)' 200 'http://localhost:8081/empresas/1/clientes' $GERENTE @('"quantidade":1', '!razaoSocial')
    Teste 'gerente: funcionarios que ele pode ler (sem o administrador)' 200 'http://localhost:8082/empresas/1/funcionarios' $GERENTE @('"quantidade":2', '!ADMINISTRADOR')
    Teste 'gerente: catalogo da propria empresa' 200 'http://localhost:8083/empresas/1/catalogo' $GERENTE @('Troca de rodas')
    Teste 'gerente: vendas da propria empresa' 200 'http://localhost:8084/empresas/1/vendas?inicio=2000-01-01&fim=2099-12-31' $GERENTE @('"quantidadeVendas":2')
    Teste 'gerente: veiculos da propria empresa' 200 'http://localhost:8085/empresas/1/veiculos' $GERENTE @('ABC-0000')
    foreach ($r in $RECURSOS) {
        $u = "http://localhost:$($PORTA[$r])/empresas/$E2/$r"
        if ($r -eq 'vendas') { $u += '?inicio=2000-01-01&fim=2099-12-31' }
        Teste "gerente em outra empresa ($r, empresa $E2) -> 403" 403 $u $GERENTE
    }
    Teste 'gerente em /relatorios/clientes recebe so a empresa dele' 200 'http://localhost:8081/relatorios/clientes' $GERENTE @('"empresaId":1', ('!"empresaId":' + $E2))
}

Write-Host ''
Write-Host "Resultado: $($script:OK) passaram, $($script:FALHA) falharam"
if ($script:FALHA -gt 0) { exit 1 } else { exit 0 }
