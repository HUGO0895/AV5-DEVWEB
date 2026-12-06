# ATVV-AUTOBOTS-MICROSERVICO-SPRING — AV5: micro-serviços de integração

Projeto acadêmico da disciplina **Desenvolvimento Web 3** — **Atividade AV5**. Sistema distribuído para lojas de manutenção veicular e venda de autopeças, construído com **Spring Boot**: o sistema principal (`automanager`) mais **5 micro-serviços RESTful** que entregam, por empresa (loja), as informações que os grupos Toyota e Volkswagen pediram na atividade **AV5**.

## Sobre o projeto

Os diretores dos grupos querem acompanhar as unidades em tempo real. Para isso, cada informação pedida virou um micro-serviço independente, protegido por **JWT**:

|Micro-serviço|Porta|O que entrega, por empresa (loja)|
|---|---|---|
|`api-clientes`|8081|Clientes com cadastro completo (documentos, telefones, endereço etc.)|
|`api-funcionarios`|8082|Funcionários com cadastro completo e perfis|
|`api-catalogo`|8083|Serviços e mercadorias disponíveis para venda|
|`api-vendas`|8084|Serviços e peças vendidos em um período|
|`api-veiculos`|8085|Veículos atendidos|

Os micro-serviços não guardam dados: consultam o `automanager` (porta 8080) por HTTP, cruzam as informações e devolvem a resposta pronta. Detalhes, rotas e exemplos em [Micro-serviços de integração](#micro-servi%C3%A7os-de-integra%C3%A7%C3%A3o); o que mudou em relação à atividade anterior em [O que mudou nesta atividade (AV5)](#o-que-mudou-nesta-atividade-av5-em-rela%C3%A7%C3%A3o-%C3%A0-anterior).

O `automanager` é a base das atividades anteriores: uma API REST que evoluiu do simples cadastro de clientes para a operação de uma oficina/loja de autopeças. Ele reúne duas atualizações, que continuam valendo:

- **Atualização de base**: empresas, usuários com perfis, veículos, mercadorias, serviços, vendas e credenciais de acesso, todos com CRUD completo e HATEOAS.
- **Atualização de segurança**: autenticação e autorização com **JWT** (Spring Security), quatro perfis de acesso (`ADMINISTRADOR`, `GERENTE`, `VENDEDOR` e `CLIENTE`) e senhas criptografadas com BCrypt.

> **Precisa estar logado?** **Sim, em todas as rotas, exceto `POST /login`** (que fica no `automanager`). Faça login, pegue o `token` da resposta e envie `Authorization: Bearer <token>` em todas as outras requisições, inclusive nos micro-serviços. Detalhes em [Segurança](#seguran%C3%A7a-jwt) e, rota por rota, em [Rotas e exemplos de JSON](#rotas-e-exemplos-de-json) e [Micro-serviços de integração](#micro-servi%C3%A7os-de-integra%C3%A7%C3%A3o).

Visão geral dos relacionamentos (modelo do `automanager`):

- **Empresa**: unidade comercial que oferece serviços e vende mercadorias. Possui endereço (1:1), telefones (1:N), usuários, mercadorias, serviços e vendas.
- **Usuário**: pessoa associada a uma empresa, com um ou mais **perfis** (`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`, `CLIENTE`, `FORNECEDOR`). Possui endereço (1:1), telefones, documentos, e-mails e credenciais (1:N), além de veículos (como proprietário) e mercadorias (como fornecedor).
- **Veículo**: pertence a um usuário (proprietário) e pode estar em vendas.
- **Mercadoria** e **Serviço**: catálogo de uma empresa; a mercadoria pode ter um usuário fornecedor.
- **Venda**: registra empresa, cliente, funcionário, veículo (opcional), mercadorias e serviços.
- **Credencial**: acesso de um usuário ao sistema, por `USUARIO_SENHA` ou `CODIGO_BARRA`. O login usa a credencial `USUARIO_SENHA`.

O `automanager` continua implementando os quatro níveis do Modelo de Maturidade de Richardson (RMM):

| Nível | Requisito                 | Como está no projeto                                                                                                                                                                |
| ----- | ------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 0     | Uso do protocolo HTTP     | API REST trocando JSON sobre HTTP                                                                                                                                                   |
| 1     | URI única por recurso     | `/login`, `/empresas`, `/usuarios`, `/veiculos`, `/mercadorias`, `/servicos`, `/vendas`, `/credenciais`, `/documentos`, `/emails`, `/enderecos` e `/telefones`, cada um com `/{id}` |
| 2     | Métodos e suas semânticas | GET, POST, PUT e DELETE com status HTTP corretos (ver [Respostas HTTP](#respostas-http-rmm-n%C3%ADvel-2))                                                                           |
| 3     | HATEOAS                   | Respostas com links para o próprio recurso, para a lista e para recursos relacionados (ver [HATEOAS](#hateoas-rmm-n%C3%ADvel-3))                                                    |

## O que mudou nesta atividade (AV5) em relação à anterior

A atividade anterior (AV4) entregou o `automanager` completo: CRUD de todos os recursos, HATEOAS e segurança com JWT e perfis. A AV5 pede **APIs RESTful para os grupos Toyota e Volkswagen acompanharem as lojas em tempo real**, cada API como um micro-serviço, protegidas por JWT e podendo se comunicar. O `automanager` **não foi alterado** (nenhum arquivo de código dele mudou); tudo da AV5 foi acrescentado ao lado dele.

|Aspecto|Atividade anterior (AV4)|Esta atividade (AV5)|
|---|---|---|
|Projetos|1 (`automanager`, porta 8080)|6: o `automanager` e 5 micro-serviços (portas 8081 a 8085)|
|Consultas por empresa (clientes, funcionários, serviços e mercadorias, vendas por período, veículos atendidos)|Não existiam: só o CRUD de cada recurso, sem agrupar por empresa|5 APIs de leitura, cada uma por empresa (`/empresas/{id}/...`) e para todas as empresas (`/relatorios/...`)|
|Comunicação|Cliente → `automanager`|Cliente → micro-serviço → (HTTP, com o mesmo token) `automanager`|
|Segurança|JWT e perfis no `automanager`|O mesmo JWT (mesma chave) validado em cada micro-serviço. Só `ADMINISTRADOR` e `GERENTE`; o gerente só enxerga a própria empresa. As regras de perfil do `automanager` continuam valendo na ponta|
|Banco de dados|H2 em memória no `automanager`|Os micro-serviços não têm banco: leem tudo do `automanager`|
|Execução|Subir o `automanager` manualmente|`subir-tudo.sh` / `subir-tudo.bat` sobem os seis projetos de uma vez|
|Testes|Testes rápidos manuais (tabela de autorização)|`testar-tudo.sh` e `testar-tudo.bat`, com 57 verificações automáticas de ponta a ponta|
|Documentação|README do `automanager`|Este README, com as seções de micro-serviços, execução, testes e limitações|

Acrescentado na AV5:

- Os projetos `api-clientes`, `api-funcionarios`, `api-catalogo`, `api-vendas` e `api-veiculos`, cada um com `pom.xml`, `mvnw`, `application.properties` e código próprios.
- Os scripts `subir-tudo.sh`, `subir-tudo.bat`, `testar-tudo.sh`, `testar-tudo.bat` e `testar-tudo.ps1` na raiz do repositório.
- Esta documentação.

Continua igual: todas as rotas, regras e respostas do `automanager` descritas nas seções de segurança, rotas, respostas HTTP, HATEOAS e modelo de dados.

## Micro-serviços de integração

Para os grupos Toyota e Volkswagen acompanharem as lojas em tempo real, foram criados **5 micro-serviços**, cada um um projeto Spring Boot independente (própria aplicação, porta e `pom.xml`), seguindo o modelo do exemplo da atividade. O `automanager` (porta 8080) continua sendo o dono dos dados; cada micro-serviço consulta o `automanager` por **HTTP** (`RestTemplate`), monta a resposta da sua responsabilidade e a devolve. Eles não têm banco de dados.

```
cliente ──(Bearer JWT)──▶ api-xxx :808x ──(mesmo Bearer JWT)──▶ automanager :8080 ──▶ H2
```

|Micro-serviço|Pasta|Porta|Informação|Rotas|
|---|---|---|---|---|
|Clientes|`api-clientes`|8081|Clientes por empresa, com cadastro completo (documentos, telefones, endereço, e-mails etc.)|`GET /empresas/{empresaId}/clientes` · `GET /relatorios/clientes`|
|Funcionários|`api-funcionarios`|8082|Funcionários (`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`) por empresa, com cadastro completo e perfis|`GET /empresas/{empresaId}/funcionarios` · `GET /relatorios/funcionarios`|
|Serviços e mercadorias|`api-catalogo`|8083|Serviços e mercadorias disponíveis para venda por empresa (nome, descrição, valor, cadastro etc.)|`GET /empresas/{empresaId}/catalogo` · `GET /relatorios/catalogo`|
|Vendas por período|`api-vendas`|8084|Serviços e peças vendidos por empresa em um período|`GET /empresas/{empresaId}/vendas?inicio=2026-01-01&fim=2026-12-31` · `GET /relatorios/vendas?inicio=...&fim=...`|
|Veículos atendidos|`api-veiculos`|8085|Veículos que constam em alguma venda da empresa|`GET /empresas/{empresaId}/veiculos` · `GET /relatorios/veiculos`|

Em cada micro-serviço, a rota `/empresas/{empresaId}/...` consulta **uma empresa** e a rota `/relatorios/...` devolve uma lista com **uma resposta por empresa** (todas as lojas que o usuário pode ver).

### Executar os micro-serviços

Use o `subir-tudo.sh` (ou `subir-tudo.bat`), descrito em [Como executar](#como-executar). Ele sobe o `automanager` e os 5 micro-serviços de uma vez.

Configuração de cada micro-serviço (`application.properties` ou variáveis de ambiente):

|Propriedade|Variável|Padrão|
|---|---|---|
|`server.port`|-|8081 a 8085, conforme a tabela|
|`automanager.url`|`AUTOMANAGER_URL`|`http://localhost:8080`|
|`jwt.secret`|`JWT_SECRET`|a mesma chave de desenvolvimento do `automanager` (**precisa ser igual à dele**)|

### Regras comuns

- **Autenticação**: faça `POST /login` no `automanager` (porta 8080) e envie `Authorization: Bearer <token>` ao micro-serviço. Ele valida a assinatura e a validade do token e repassa o mesmo token ao `automanager`, que continua aplicando as regras de perfil. Sem token ou com token inválido: `401`.
- **Autorização**: `ADMINISTRADOR` consulta qualquer empresa; `GERENTE` consulta só a empresa a que pertence (outra empresa responde `403`; em `/relatorios/...` ele recebe só a sua). Demais perfis recebem `403`. O nome da empresa (`razaoSocial` e `nomeFantasia`) só aparece para o administrador, porque `/empresas` é restrito a ele no `automanager`.
- **Período** (`api-vendas`): `inicio` e `fim` no formato `yyyy-MM-dd`, obrigatórios e inclusivos. Faltando, em formato errado ou com `fim` antes de `inicio`, a resposta é `400`. A resposta traz cada venda com serviços e mercadorias detalhados e o `total`, além de `totalServicos`, `totalMercadorias`, `totalGeral` e `quantidadeVendas`.
- **Erros do `automanager`** (`404` de empresa inexistente, `502` se ele estiver fora do ar etc.) são repassados com o mesmo formato JSON (`titulo` e `message`).
- **O que o gerente enxerga**: ele só recebe o que o `automanager` deixa ele ler. Por isso, em `funcionarios`, o gerente da empresa 1 recebe 2 funcionários (gerente e vendedor) e o administrador recebe 3, porque o `automanager` não permite que um gerente leia usuários administradores.
- **Conteúdo dos itens**: usuários, serviços, mercadorias, veículos e vendas vêm como o `automanager` os devolve (com os mesmos campos e os mesmos `links`, que apontam para `http://localhost:8080/...`). O que os micro-serviços acrescentam é o envelope por empresa (`empresaId`, `razaoSocial`, `nomeFantasia`, `quantidade` e os totais de vendas). O HATEOAS (RMM nível 3) continua sendo do `automanager`.
- **Veículo atendido**: o veículo não tem vínculo direto com a empresa, então conta como atendido o veículo que consta em alguma venda da empresa.
- **Período e fuso horário**: o intervalo `inicio`/`fim` é interpretado no fuso do servidor do micro-serviço, que deve ser o mesmo do `automanager`.

Exemplo:

```bash
TOKEN=$(curl -s -X POST localhost:8080/login -H 'Content-Type: application/json' \
  -d '{"nomeUsuario":"dompedroadmin","senha":"123456"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" localhost:8081/empresas/1/clientes
curl -H "Authorization: Bearer $TOKEN" localhost:8082/empresas/1/funcionarios
curl -H "Authorization: Bearer $TOKEN" localhost:8083/empresas/1/catalogo
curl -H "Authorization: Bearer $TOKEN" "localhost:8084/empresas/1/vendas?inicio=2026-01-01&fim=2026-12-31"
curl -H "Authorization: Bearer $TOKEN" localhost:8085/relatorios/veiculos
```

Resposta de `GET localhost:8085/empresas/1/veiculos` (resumida):

```json
{
  "empresaId": 1,
  "razaoSocial": "Car service toyota ltda",
  "nomeFantasia": "Car service manutenção veicular",
  "quantidade": 1,
  "veiculos": [ { "id": 1, "tipo": "SUV", "modelo": "corolla-cross", "placa": "ABC-0000", "proprietario": 3, "vendas": [1, 2] } ]
}
```

### Testes rápidos

|Perfil logado|Requisição|Esperado|
|---|---|---|
|(sem token)|`GET :8081/empresas/1/clientes`|`401`|
|`VENDEDOR` ou `CLIENTE`|`GET :8081/empresas/1/clientes`|`403`|
|`GERENTE` (empresa 1)|`GET :8081/empresas/1/clientes`|`200`|
|`GERENTE` (empresa 1)|`GET :8081/empresas/2/clientes`|`403`|
|`ADMINISTRADOR`|`GET :8081/empresas/999/clientes`|`404`|
|`ADMINISTRADOR`|`GET :8084/empresas/1/vendas` (sem datas)|`400`|
|`ADMINISTRADOR`|`GET :8084/empresas/1/vendas?inicio=2026-12-31&fim=2026-01-01`|`400`|

### Testes automáticos

O `testar-tudo.sh` (e o `testar-tudo.bat`, que faz o mesmo no Windows) faz as chamadas acima e outras, com 57 verificações:

- as portas 8080 a 8085 estão no ar; login válido devolve token e senha errada devolve `401`;
- segurança nos 5 micro-serviços: sem token e token inválido (`401`); `VENDEDOR` e `CLIENTE` (`403`);
- dados da empresa 1 como administrador: 1 cliente (com CPF e nome da empresa), 3 funcionários (sem o fornecedor), 3 serviços e a mercadoria, 1 veículo;
- vendas por período: 2 vendas com serviços 180, mercadorias 600 e total 780; `fim` inclusivo; período antigo com 0 vendas; datas ausentes, em formato errado ou com `fim` antes de `inicio` (`400`);
- empresa inexistente (`404`) nos 5 micro-serviços;
- isolamento entre lojas: o script cria a empresa 2 (vazia), confere que o administrador vê as duas nas rotas `/relatorios/...` e que o gerente da empresa 1 lê a própria loja, recebe `403` na empresa 2 e só recebe a própria loja em `/relatorios/clientes`.

O script cria uma empresa nova a cada execução; ela some quando o `automanager` é reiniciado (H2 em memória).

### Limitações conhecidas

- **Desempenho**: cada consulta busca no `automanager` as listas completas (usuários, serviços, vendas etc.) e filtra por empresa. As rotas `/relatorios/...` repetem isso para cada empresa, então ficam lentas com muitas lojas.
- **Perfis no token**: o micro-serviço decide o acesso pelos perfis que estão no token (válido por 2 horas); a empresa do gerente é lida do `automanager` a cada consulta, e o `automanager` reavalia as regras de perfil a cada chamada.
- **Código repetido**: o filtro JWT, o cliente HTTP e o tratamento de erros existem nos cinco projetos, porque cada micro-serviço é independente.
- **Não cobertos pelos testes automáticos**: `automanager` fora do ar (esperado `502`), token válido com outra chave ou expirado, usuário só com perfil `FORNECEDOR`, `/relatorios/...` do gerente além de `clientes`, catálogo, funcionários e vendas de uma empresa 2 com dados, id de empresa que não é número e método HTTP não permitido.

## Tecnologias

- Java 17
- Spring Boot 2.6.3
- Spring Data JPA / Spring Data JDBC
- Spring HATEOAS
- Spring Security (autenticação e autorização por perfil, `@PreAuthorize`)
- JWT com [jjwt](https://github.com/jwtk/jjwt) 0.11.5 (HS256)
- BCrypt para as senhas
- Banco de dados H2 (em memória, usado em runtime)
- Bean Validation (`javax.validation`)
- Lombok
- Maven (com wrapper `mvnw`)

Micro-serviços (`api-*`):

- Java 17 e Spring Boot 2.6.3 (Spring Web)
- `RestTemplate` para chamar o `automanager` por HTTP e Jackson (`JsonNode`) para montar as respostas
- JWT com jjwt 0.11.5 (HS256), validado por um filtro próprio
- Maven (com wrapper `mvnw`)
- Sem banco de dados, sem JPA e sem Spring Security

## Estrutura do projeto

O repositório tem seis projetos Spring Boot: `automanager` (sistema principal, porta 8080) e cinco micro-serviços de consulta (`api-clientes`, `api-funcionarios`, `api-catalogo`, `api-vendas` e `api-veiculos`, portas 8081 a 8085, ver [Micro-serviços de integração](#micro-servi%C3%A7os-de-integra%C3%A7%C3%A3o)). A árvore abaixo é a do `automanager`.

```
atvv-autobots-microservico-spring/automanager
├── src/main/java/com/autobots/automanager
│   ├── controles/        # Controllers REST (um por recurso)
│   ├── Servicos/         # Regras de negócio (e Localizador, que busca entidades ou lança 404)
│   ├── repositorios/     # Interfaces JPA Repository
│   ├── entidades/        # Entidades JPA (Empresa, Usuario, Veiculo, Mercadoria, Servico, Venda, Credencial...)
│   ├── enumeracoes/      # PerfilUsuario, TipoCredencial, TipoVeiculo, TipoDocumento
│   ├── DTO/Request/      # DTOs de entrada (criação/atualização)
│   ├── DTO/Response/     # DTOs de saída (estendem RepresentationModel para carregar links)
│   ├── Mappers/          # Conversão entre entidades e DTOs
│   ├── modelos/          # Adicionadores de links HATEOAS (AdicionadorLink<T> e um por recurso)
│   ├── seguranca/        # Login, JWT, filtro, configuração do Spring Security e regras por perfil (Autorizador)
│   └── exceptions/       # Tratamento global de erros
└── src/test/             # Testes automatizados
```

Raiz do repositório e micro-serviços:

```
<raiz do repositório>
├── README.md
├── subir-tudo.sh / subir-tudo.bat      # sobem o automanager e os 5 micro-serviços
├── testar-tudo.sh / testar-tudo.bat    # testes de ponta a ponta (o .bat usa o testar-tudo.ps1)
├── testar-tudo.ps1
└── atvv-autobots-microservico-spring
    ├── automanager/                    # sistema principal, porta 8080
    ├── api-clientes/                   # porta 8081
    ├── api-funcionarios/               # porta 8082
    ├── api-catalogo/                   # porta 8083
    ├── api-vendas/                     # porta 8084
    └── api-veiculos/                   # porta 8085

api-<nome>/src/main/java/com/autobots/<nome>      # <nome>: clientes, funcionarios, catalogo, vendas ou veiculos
├── Api<Nome>Application.java           # classe principal (Spring Boot)
├── controles/ConsultaControle.java     # as duas rotas do micro-serviço
├── servicos/ConsultaService.java       # regra da consulta (filtra por empresa e monta a resposta)
├── cliente/AutomanagerCliente.java     # chamadas HTTP ao automanager, repassando o token
├── seguranca/                          # JwtFiltro (valida o token e o perfil), UsuarioToken, ErroResposta
└── excecoes/                           # erros no mesmo formato do automanager (titulo e message)
```

## Como executar

Pré-requisitos: JDK 17 ou superior (o projeto foi executado também com o Java 21) e acesso à internet na primeira execução, para o Maven baixar as dependências. O Maven já vem no projeto (wrapper `mvnw`).

Tudo é iniciado pelos scripts da raiz do repositório (a pasta que contém este README). Eles sobem o `automanager` (porta 8080), esperam ele responder e só então iniciam os 5 micro-serviços (8081 a 8085).

**Linux, macOS ou Git Bash:**

```bash
chmod +x subir-tudo.sh testar-tudo.sh   # só na primeira vez: dá permissão de execução
./subir-tudo.sh                         # sobe tudo; Ctrl+C encerra todos; logs em atvv-autobots-microservico-spring/logs/
```

**Windows:** dê dois cliques em `subir-tudo.bat` ou rode `subir-tudo.bat` no terminal. Ele abre uma janela por projeto; feche as janelas para encerrar.

A primeira subida demora mais, porque cada projeto baixa suas dependências. Quando terminar, o `automanager` responde em `http://localhost:8080` e os micro-serviços em `http://localhost:8081` a `8085`.

Se não conseguir rodar, apague a pasta `target` do projeto com problema e tente de novo.

### Testar tudo de uma vez

Com tudo no ar e o banco recém-iniciado (os testes esperam os dados iniciais abaixo):

**Linux, macOS ou Git Bash:**

```bash
./testar-tudo.sh
```

**Windows:** dê dois cliques em `testar-tudo.bat` ou rode `testar-tudo.bat` no terminal. Ele chama o `testar-tudo.ps1` (mantenha os dois arquivos na mesma pasta) e usa o `curl` e o PowerShell que já vêm no Windows 10 ou superior.

Última execução: **57 passaram, 0 falharam** (06/12/2026). O que o script cobre está em [Testes automáticos](#testes-autom%C3%A1ticos).

### Dados iniciais

Ao subir, a aplicação já carrega dados de exemplo. O banco H2 fica em memória, então tudo volta a esse estado a cada reinicialização, e os registros criados depois recebem IDs a partir do fim desses dados. Os exemplos de JSON deste README usam estes IDs; ajuste conforme o que existir no seu banco (confira com um `GET` da lista).

| O que                 | ID       | Observação                                  |
| --------------------- | -------- | ------------------------------------------- |
| Empresa               | 1        |                                             |
| Usuário vendedor      | 1        | login `dompedrofuncionario`                 |
| Usuário fornecedor    | 2        | login `dompedrofornecedor`                  |
| Usuário cliente       | 3        | login `dompedrocliente`                     |
| Usuário administrador | 4        | login `dompedroadmin`                       |
| Usuário gerente       | 5        | login `dompedrogerente`                     |
| Veículo               | 1        | do cliente 3                                |
| Mercadoria            | 1        | do fornecedor 2                             |
| Serviços              | 1, 2 e 3 | troca de rodas, alinhamento e balanceamento |
| Vendas                | 1 e 2    | cliente 3, vendedor 1                       |

A senha de todos os usuários de teste é `123456`. Todos pertencem à empresa 1.

## Segurança (JWT)

A API usa **Spring Security** com autenticação e autorização via **JSON Web Token (JWT)**, sem sessão (stateless).

### Como autenticar

1. `POST /login` (**única rota que não exige login**) com o corpo:

```json
{ "nomeUsuario": "dompedroadmin", "senha": "123456" }
```

Resposta `200`:

```json
{ "token": "eyJhbGciOi...", "tipo": "Bearer", "expiraEmMs": 7200000, "usuarioId": 4, "perfis": ["ADMINISTRADOR"] }
```

2. Envie o token em todas as demais requisições, no header `Authorization: Bearer <token>`.

| Situação                                               | Resposta |
| ------------------------------------------------------ | -------- |
| Usuário/senha inválidos ou credencial inativa          | `401`    |
| Sem token, token inválido ou expirado                  | `401`    |
| Logado, mas o perfil não tem permissão para a operação | `403`    |

Os erros `401` e `403` seguem o mesmo formato JSON dos demais erros (`titulo` e `message`):

`401`

```json
{ "titulo": "Não autenticado", "message": "Informe um token JWT válido no header Authorization (Bearer)" }
```

`403`

```json
{ "titulo": "Acesso negado", "message": "Seu perfil não tem permissão para esta operação" }
```

### Usuários de teste (senha `123456`)

|Perfil|nomeUsuario|
|---|---|
|`ADMINISTRADOR`|`dompedroadmin`|
|`GERENTE`|`dompedrogerente`|
|`VENDEDOR`|`dompedrofuncionario`|
|`CLIENTE`|`dompedrocliente`|
|`FORNECEDOR` (sem permissões na API)|`dompedrofornecedor`|

### Perfis e autorizações

|Perfil|Autorizações|
|---|---|
|`ADMINISTRADOR`|CRUD em toda a aplicação, inclusive criar e remover usuários administradores.|
|`GERENTE`|CRUD sobre usuários `GERENTE`, `VENDEDOR` e `CLIENTE` (nunca `ADMINISTRADOR`); CRUD sobre serviços, vendas e mercadorias.|
|`VENDEDOR`|CRUD sobre usuários `CLIENTE`; leitura de serviços e mercadorias; cria vendas feitas por si mesmo (`funcionarioId` = seu id) e lê apenas as suas vendas.|
|`CLIENTE`|Lê o próprio cadastro; lê apenas as vendas em que foi o consumidor.|

Permissões por recurso (**CRUD** = listar, buscar, cadastrar, atualizar e excluir; **R** = só leitura; **-** = sem acesso, `403`):

|Recurso|`ADMINISTRADOR`|`GERENTE`|`VENDEDOR`|`CLIENTE`|
|---|---|---|---|---|
|Empresas (inclui telefones e endereço da empresa e a associação de usuários)|CRUD|-|-|-|
|Usuários|CRUD em todos|CRUD, exceto administradores|CRUD apenas em clientes; lê o próprio cadastro|R, só o próprio cadastro|
|Telefones, documentos, e-mails, endereços, credenciais e veículos de usuários|CRUD|CRUD, exceto de administradores|CRUD apenas de clientes; lê os próprios|R, só os próprios|
|Serviços e mercadorias|CRUD|CRUD|R|-|
|Vendas|CRUD|CRUD|cria só vendas feitas por si; lê só as suas|R, só as que consumiu|

Regras complementares (a tabela de perfis não cita estes recursos):

- Telefones, documentos, e-mails, endereço, credenciais e veículos de um usuário seguem a regra do usuário dono: quem pode gerenciar o usuário pode gerenciar seus dados; o próprio usuário só os lê.
- Nas listagens (`GET` da coleção) cada perfil recebe apenas os registros que pode ler.
- Um usuário com mais de um perfil recebe a soma das permissões. Usuário só com `FORNECEDOR` não tem permissões na API.
- A regra fica centralizada em `seguranca/Autorizador.java` e é aplicada com `@PreAuthorize` nos controllers.

### Como funciona

- **Login** (`seguranca/AutenticacaoControle`): confere `nomeUsuario` e `senha` (BCrypt) e rejeita credenciais inativas. Se estiver tudo certo, atualiza o `ultimoAcesso` e devolve o token.
- **Token** (`seguranca/JwtServico`): assinado com HS256. Leva o usuário (`sub`), o `uid` e os `perfis`, e expira conforme `jwt.expiracao-ms`.
- **Filtro** (`seguranca/JwtFiltro`): a cada requisição valida o token e recarrega o usuário do banco. Se os perfis mudarem ou a credencial for inativada, vale na hora.
- **Configuração** (`seguranca/ConfiguracaoSeguranca`): sem sessão (stateless), CSRF desativado (a API usa token, não cookie), `POST /login` público e todo o resto autenticado.
- **Erros** (`seguranca/RespostasSeguranca` e `ManipuladorGlobalDeErros`): `401` e `403` em JSON.

### Configuração

Em `application.properties` (ou variáveis de ambiente):

|Propriedade|Variável|Padrão|
|---|---|---|
|`jwt.secret`|`JWT_SECRET`|chave de desenvolvimento (mínimo 32 caracteres; **troque em produção**)|
|`jwt.expiracao-ms`|`JWT_EXPIRACAO_MS`|`7200000` (2 horas)|

### Exemplo com curl

```bash
TOKEN=$(curl -s -X POST localhost:8080/login -H 'Content-Type: application/json' \
  -d '{"nomeUsuario":"dompedrogerente","senha":"123456"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" localhost:8080/vendas
```

### Testes rápidos de autorização

|Perfil logado|Requisição|Esperado|
|---|---|---|
|(sem token)|`GET /vendas`|`401`|
|`GERENTE`|`GET /empresas`|`403`|
|`GERENTE`|`POST /usuarios` com `"perfis": ["ADMINISTRADOR"]`|`403`|
|`VENDEDOR`|`POST /servicos`|`403`|
|`VENDEDOR`|`POST /usuarios` com `"perfis": ["CLIENTE"]`|`201`|
|`VENDEDOR`|`POST /vendas` com `"funcionarioId": 1` (o próprio id)|`201`|
|`VENDEDOR`|`POST /vendas` com `"funcionarioId": 5` (outro usuário)|`403`|
|`CLIENTE`|`GET /usuarios/3` (o próprio cadastro)|`200`|
|`CLIENTE`|`GET /usuarios/1` (cadastro de outro)|`403`|
|`CLIENTE`|`POST /vendas`|`403`|

## Rotas e exemplos de JSON

Esta seção descreve as rotas do `automanager` (porta 8080). As rotas dos micro-serviços estão em [Micro-serviços de integração](#micro-servi%C3%A7os-de-integra%C3%A7%C3%A3o).

Regras válidas para todas as rotas, **menos o login**:

- Exigem login: header `Authorization: Bearer <token>`. Sem ele, a resposta é `401`.
- Requisições com corpo usam `Content-Type: application/json`.
- Datas seguem o formato `yyyy-MM-dd`.
- Nos **PUT**, o `id` é obrigatório e os demais campos são opcionais: o que for omitido não é alterado.
- `GET` e `DELETE` não têm corpo; o `id` vai na URL.
- Em cada tabela, a coluna **Login?** diz se precisa estar logado e **Quem pode** diz quais perfis passam (os demais recebem `403`).

Valores aceitos nos enums:

|Campo|Valores|
|---|---|
|`perfis`|`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`, `CLIENTE`, `FORNECEDOR`|
|`tipo` (veículo)|`HATCH`, `SEDA`, `SUV`, `PICKUP`, `SW`|
|`tipo` (documento)|`CPF`, `CNPJ`, `RG`, `CNH`, `PASSAPORTE`|
|`tipo` (credencial)|`USUARIO_SENHA`, `CODIGO_BARRA`|

Resumo de todas as rotas:

|Recurso|Rota|Login?|
|---|---|---|
|Login|`POST /login`|**Não**|
|Empresa|`/empresas`, `/empresas/{id}`, `/empresas/{empresaId}/usuarios/{usuarioId}`|Sim|
|Usuário|`/usuarios`, `/usuarios/{id}`|Sim|
|Veículo|`/veiculos`, `/veiculos/{id}`|Sim|
|Mercadoria|`/mercadorias`, `/mercadorias/{id}`|Sim|
|Serviço|`/servicos`, `/servicos/{id}`|Sim|
|Venda|`/vendas`, `/vendas/{id}`|Sim|
|Credencial|`/credenciais`, `/credenciais/{id}`|Sim|
|Documento|`/documentos`, `/documentos/{id}`|Sim|
|E-mail|`/emails`, `/emails/{id}`|Sim|
|Telefone|`/telefones`, `/telefones/{id}`|Sim|
|Endereço|`/enderecos`, `/enderecos/{id}`|Sim|

### Login

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|POST|`/login`|**Não**|qualquer um com credencial ativa|`nomeUsuario` e `senha` (obrigatórios)|

`POST /login` → `200` com o token (ou `401` se usuário/senha estiverem errados)

```json
{ "nomeUsuario": "dompedrogerente", "senha": "123456" }
```

Resposta:

```json
{ "token": "eyJhbGciOi...", "tipo": "Bearer", "expiraEmMs": 7200000, "usuarioId": 5, "perfis": ["GERENTE"] }
```

### Empresas

Só o `ADMINISTRADOR` acessa (os demais perfis recebem `403`). Exige `Authorization: Bearer <token>`.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/empresas`|Sim|`ADMINISTRADOR`|sem corpo|
|GET|`/empresas/{id}`|Sim|`ADMINISTRADOR`|sem corpo|
|POST|`/empresas`|Sim|`ADMINISTRADOR`|JSON abaixo|
|PUT|`/empresas`|Sim|`ADMINISTRADOR`|JSON abaixo|
|DELETE|`/empresas/{id}`|Sim|`ADMINISTRADOR`|sem corpo|
|POST|`/empresas/{empresaId}/usuarios/{usuarioId}`|Sim|`ADMINISTRADOR`|sem corpo (`204`)|
|DELETE|`/empresas/{empresaId}/usuarios/{usuarioId}`|Sim|`ADMINISTRADOR`|sem corpo (`204`; `404` se o usuário não pertence à empresa)|

`POST /empresas` (aceita endereço e telefones aninhados)

```json
{
  "razaoSocial": "Autobots Manutenção Veicular LTDA",
  "nomeFantasia": "Autobots",
  "endereco": {
    "estado": "SP", "cidade": "São José dos Campos", "bairro": "Centro",
    "rua": "Rua das Oficinas", "numero": "100", "codigoPostal": "12200-000"
  },
  "telefones": [{ "ddd": "12", "numero": "999990000" }]
}
```

`PUT /empresas`

```json
{ "id": 1, "razaoSocial": "Autobots LTDA", "nomeFantasia": "Autobots Matriz" }
```

Também é possível informar `empresaId` ao cadastrar ou atualizar um usuário.

### Usuários

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/usuarios`|Sim|qualquer perfil logado; cada um recebe só os usuários que pode ler|sem corpo|
|GET|`/usuarios/{id}`|Sim|`ADMINISTRADOR`; `GERENTE` (não administradores); `VENDEDOR` (clientes e ele mesmo); `CLIENTE` (só ele mesmo)|sem corpo|
|POST|`/usuarios`|Sim|`ADMINISTRADOR`; `GERENTE` (perfis sem `ADMINISTRADOR`); `VENDEDOR` (somente `CLIENTE`)|JSON abaixo|
|PUT|`/usuarios`|Sim|mesma regra do POST (vale para o usuário atual e para os perfis novos)|JSON abaixo|
|DELETE|`/usuarios/{id}`|Sim|`ADMINISTRADOR`; `GERENTE` (não administradores); `VENDEDOR` (só clientes)|sem corpo|

`POST /usuarios` (exige ao menos um perfil; aceita endereço, telefones, documentos e e-mails aninhados)

```json
{
  "nome": "Maria Silva",
  "nomeSocial": "Maria",
  "perfis": ["CLIENTE"],
  "empresaId": 1,
  "endereco": {
    "estado": "SP", "cidade": "Taubaté", "bairro": "Centro",
    "rua": "Rua B", "numero": "20", "codigoPostal": "12000-000"
  },
  "telefones": [{ "ddd": "12", "numero": "988887777" }],
  "documentos": [{ "tipo": "CPF", "numero": "11122233344", "dataEmissao": "2020-01-15" }],
  "emails": [{ "endereco": "maria@email.com" }]
}
```

`POST /usuarios` criando um administrador (só `ADMINISTRADOR`; `GERENTE` e `VENDEDOR` recebem `403`)

```json
{ "nome": "Novo Administrador", "perfis": ["ADMINISTRADOR"], "empresaId": 1 }
```

`PUT /usuarios`

```json
{ "id": 3, "nome": "Maria Souza", "nomeSocial": "Maria", "perfis": ["CLIENTE"], "empresaId": 1 }
```

### Veículos

O veículo segue a regra do proprietário: quem pode gerenciar o usuário proprietário pode gerenciar o veículo, e o próprio proprietário só lê.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/veiculos`|Sim|qualquer perfil logado; cada um recebe só os que pode ler|sem corpo|
|GET|`/veiculos/{id}`|Sim|quem gerencia o proprietário, ou o próprio proprietário|sem corpo|
|POST|`/veiculos`|Sim|quem gerencia o proprietário (`proprietarioId`)|JSON abaixo|
|PUT|`/veiculos`|Sim|quem gerencia o veículo atual e o novo proprietário, se mudar|JSON abaixo|
|DELETE|`/veiculos/{id}`|Sim|quem gerencia o proprietário|sem corpo|

`POST /veiculos` (exige `proprietarioId`)

```json
{ "tipo": "SUV", "modelo": "Corolla Cross", "placa": "ABC1D23", "proprietarioId": 3 }
```

`PUT /veiculos`

```json
{ "id": 1, "tipo": "SUV", "modelo": "Corolla Cross Hybrid", "placa": "ABC1D23", "proprietarioId": 3 }
```

### Mercadorias

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/mercadorias`|Sim|`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`|sem corpo|
|GET|`/mercadorias/{id}`|Sim|`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`|sem corpo|
|POST|`/mercadorias`|Sim|`ADMINISTRADOR`, `GERENTE`|JSON abaixo|
|PUT|`/mercadorias`|Sim|`ADMINISTRADOR`, `GERENTE`|JSON abaixo|
|DELETE|`/mercadorias/{id}`|Sim|`ADMINISTRADOR`, `GERENTE`|sem corpo|

`POST /mercadorias` (exige `empresaId`; `fornecedorId` é opcional e precisa ser um usuário com perfil `FORNECEDOR`)

```json
{
  "nome": "Filtro de óleo",
  "descricao": "Filtro de óleo original",
  "validade": "2030-01-01",
  "fabricao": "2025-01-01",
  "quantidade": 10,
  "valor": 49.9,
  "empresaId": 1,
  "fornecedorId": 2
}
```

`PUT /mercadorias`

```json
{ "id": 1, "nome": "Filtro de óleo", "quantidade": 20, "valor": 59.9, "fornecedorId": 2 }
```

### Serviços

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/servicos`|Sim|`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`|sem corpo|
|GET|`/servicos/{id}`|Sim|`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`|sem corpo|
|POST|`/servicos`|Sim|`ADMINISTRADOR`, `GERENTE`|JSON abaixo|
|PUT|`/servicos`|Sim|`ADMINISTRADOR`, `GERENTE`|JSON abaixo|
|DELETE|`/servicos/{id}`|Sim|`ADMINISTRADOR`, `GERENTE`|sem corpo|

`POST /servicos` (exige `empresaId`)

```json
{ "nome": "Troca de óleo", "descricao": "Troca completa", "valor": 120.0, "empresaId": 1 }
```

`PUT /servicos`

```json
{ "id": 1, "nome": "Troca de óleo", "descricao": "Troca completa com filtro", "valor": 150.0 }
```

### Vendas

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/vendas`|Sim|`ADMINISTRADOR` e `GERENTE` (todas); `VENDEDOR` (só as feitas por ele); `CLIENTE` (só as dele)|sem corpo|
|GET|`/vendas/{id}`|Sim|mesma regra da lista (`403` se a venda não for dele)|sem corpo|
|POST|`/vendas`|Sim|`ADMINISTRADOR`, `GERENTE`; `VENDEDOR` só com `funcionarioId` igual ao próprio id|JSON abaixo|
|PUT|`/vendas`|Sim|`ADMINISTRADOR`, `GERENTE`|JSON abaixo|
|DELETE|`/vendas/{id}`|Sim|`ADMINISTRADOR`, `GERENTE`|sem corpo|

`POST /vendas` (exige `empresaId`, `clienteId` e `funcionarioId`; `veiculoId`, `mercadoriaIds` e `servicoIds` são opcionais)

```json
{
  "identificacao": "VENDA-001",
  "empresaId": 1,
  "clienteId": 3,
  "funcionarioId": 1,
  "veiculoId": 1,
  "mercadoriaIds": [1],
  "servicoIds": [1, 2]
}
```

`PUT /vendas` (se `mercadoriaIds` ou `servicoIds` forem enviados, substituem a lista atual)

```json
{
  "id": 1,
  "identificacao": "VENDA-001-B",
  "clienteId": 3,
  "funcionarioId": 1,
  "veiculoId": 1,
  "mercadoriaIds": [1],
  "servicoIds": [1]
}
```

### Credenciais

A credencial segue a regra do usuário dono: quem pode gerenciar o usuário pode gerenciar as credenciais dele, e o próprio usuário só lê. A senha é guardada com BCrypt e nunca é devolvida nas respostas.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/credenciais`|Sim|qualquer perfil logado; cada um recebe só as que pode ler|sem corpo|
|GET|`/credenciais/{id}`|Sim|quem gerencia o usuário dono, ou o próprio dono|sem corpo|
|POST|`/credenciais`|Sim|quem gerencia o usuário (`usuarioId`)|JSON abaixo|
|PUT|`/credenciais`|Sim|quem gerencia o usuário dono|JSON abaixo|
|DELETE|`/credenciais/{id}`|Sim|quem gerencia o usuário dono|sem corpo|

`POST /credenciais` com usuário e senha (exige `nomeUsuario` e `senha`; o `nomeUsuario` é único)

```json
{ "usuarioId": 3, "tipo": "USUARIO_SENHA", "nomeUsuario": "maria", "senha": "123456" }
```

`POST /credenciais` com código de barras (exige `codigo`)

```json
{ "usuarioId": 3, "tipo": "CODIGO_BARRA", "codigo": 123456789 }
```

`PUT /credenciais`

```json
{ "id": 3, "senha": "novaSenha", "inativo": false }
```

### Documentos

Segue a regra do usuário dono (igual às credenciais).

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/documentos`|Sim|qualquer perfil logado; cada um recebe só os que pode ler|sem corpo|
|GET|`/documentos/{id}`|Sim|quem gerencia o usuário dono, ou o próprio dono|sem corpo|
|POST|`/documentos`|Sim|quem gerencia o usuário (`usuarioId`)|JSON abaixo|
|PUT|`/documentos`|Sim|quem gerencia o usuário dono|JSON abaixo|
|DELETE|`/documentos/{id}`|Sim|quem gerencia o usuário dono|sem corpo|

`POST /documentos` (exige `usuarioId`; o `numero` é único)

```json
{ "tipo": "RG", "numero": "998877", "dataEmissao": "2019-05-10", "usuarioId": 3 }
```

`PUT /documentos`

```json
{ "id": 3, "tipo": "RG", "numero": "998878", "dataEmissao": "2019-05-10" }
```

### E-mails

Segue a regra do usuário dono.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/emails`|Sim|qualquer perfil logado; cada um recebe só os que pode ler|sem corpo|
|GET|`/emails/{id}`|Sim|quem gerencia o usuário dono, ou o próprio dono|sem corpo|
|POST|`/emails`|Sim|quem gerencia o usuário (`usuarioId`)|JSON abaixo|
|PUT|`/emails`|Sim|quem gerencia o usuário dono|JSON abaixo|
|DELETE|`/emails/{id}`|Sim|quem gerencia o usuário dono|sem corpo|

`POST /emails` (exige `usuarioId`)

```json
{ "endereco": "joao@email.com", "usuarioId": 3 }
```

`PUT /emails`

```json
{ "id": 3, "endereco": "joao.novo@email.com" }
```

### Telefones

Telefone de usuário segue a regra do usuário dono. Telefone de empresa só o `ADMINISTRADOR` acessa.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/telefones`|Sim|qualquer perfil logado; cada um recebe só os que pode ler|sem corpo|
|GET|`/telefones/{id}`|Sim|quem gerencia o usuário dono, ou o próprio dono (empresa: `ADMINISTRADOR`)|sem corpo|
|POST|`/telefones`|Sim|quem gerencia o usuário (`usuarioId`); com `empresaId`, só `ADMINISTRADOR`|JSON abaixo|
|PUT|`/telefones`|Sim|quem gerencia o dono do telefone|JSON abaixo|
|DELETE|`/telefones/{id}`|Sim|quem gerencia o dono do telefone|sem corpo|

`POST /telefones` de um usuário (exige `usuarioId` **ou** `empresaId`, nunca os dois nem nenhum: `400`)

```json
{ "ddd": "12", "numero": "977776666", "usuarioId": 3 }
```

`POST /telefones` de uma empresa (só `ADMINISTRADOR`)

```json
{ "ddd": "12", "numero": "966665555", "empresaId": 1 }
```

`PUT /telefones`

```json
{ "id": 2, "ddd": "12", "numero": "911112222" }
```

### Endereços

Endereço de usuário segue a regra do usuário dono. Endereço de empresa (ou sem dono) só o `ADMINISTRADOR` acessa.

|Método|Rota|Login?|Quem pode|Corpo|
|---|---|---|---|---|
|GET|`/enderecos`|Sim|qualquer perfil logado; cada um recebe só os que pode ler|sem corpo|
|GET|`/enderecos/{id}`|Sim|quem gerencia o usuário dono, ou o próprio dono (empresa: `ADMINISTRADOR`)|sem corpo|
|POST|`/enderecos`|Sim|quem gerencia o usuário (`usuarioId`); com `empresaId` ou sem dono, só `ADMINISTRADOR`|JSON abaixo|
|PUT|`/enderecos`|Sim|quem gerencia o dono do endereço|JSON abaixo|
|DELETE|`/enderecos/{id}`|Sim|quem gerencia o dono do endereço|sem corpo|

`POST /enderecos` (com `usuarioId` ou `empresaId`, vira o endereço daquele dono, nunca os dois)

```json
{
  "estado": "RJ", "cidade": "Rio de Janeiro", "bairro": "Centro",
  "rua": "Rua C", "numero": "5", "codigoPostal": "20000-000",
  "informacoesAdicionais": "Sala 2",
  "usuarioId": 3
}
```

`PUT /enderecos`

```json
{ "id": 4, "cidade": "Niterói", "informacoesAdicionais": "Sala 3" }
```

### Regras de negócio

- **Venda**: o cliente precisa ter o perfil `CLIENTE` e o funcionário o perfil `VENDEDOR` (ou `GERENTE`/`ADMINISTRADOR`); o veículo, se informado, precisa pertencer ao cliente; mercadorias e serviços precisam pertencer à empresa da venda. O campo `identificacao` é único (`409` se repetir). A resposta inclui `total`, calculado na hora somando o valor das mercadorias e dos serviços; se um preço mudar depois, o total das vendas existentes muda junto.
- **Mercadoria**: se `fornecedorId` for informado, o usuário precisa ter o perfil `FORNECEDOR` (vale no cadastro e na atualização; `400` caso contrário).
- **Credencial**: `USUARIO_SENHA` exige `nomeUsuario` e `senha`; `CODIGO_BARRA` exige `codigo`. A senha é guardada com BCrypt (no cadastro e na atualização) e nunca é devolvida nas respostas.
- **Documento**: o `numero` é único (`409` se repetir).
- **Telefone**: pertence a um usuário **ou** a uma empresa, nunca aos dois nem a nenhum (`400`).
- **Exclusão de usuário**: bloqueada com `409` se ele tiver vendas ou veículos vinculados. Mercadorias que ele fornecia continuam existindo, sem fornecedor.
- **Exclusão de veículo**: bloqueada com `409` se houver vendas vinculadas.
- **Exclusão de empresa**: remove também suas vendas, mercadorias, serviços, usuários e os veículos desses usuários.

## Respostas HTTP (RMM nível 2)

Todos os controllers devolvem `ResponseEntity` com o status adequado a cada operação:

|Operação|Sucesso|Falha|
|---|---|---|
|GET (lista)|`200 OK` com a lista|`401` sem login; `403` sem permissão|
|GET (por id)|`200 OK` com o recurso|`401` sem login; `403` sem permissão; `404 Not Found` se o id não existe|
|POST|`201 Created`, sem corpo, com o header `Location` apontando para o novo recurso|`400 Bad Request` se os dados são inválidos; `401` sem login; `403` sem permissão; `404 Not Found` se uma entidade referenciada (empresa, usuário, veículo etc.) não existe; `409 Conflict` se há valor duplicado|
|PUT|`204 No Content`|`400 Bad Request` se os dados são inválidos; `401` sem login; `403` sem permissão; `404 Not Found` se o id não existe|
|DELETE|`204 No Content`|`401` sem login; `403` sem permissão; `404 Not Found` se o id não existe; `409 Conflict` se há vínculos que impedem a exclusão|

O corpo de erro tem os campos `titulo` e `message`. Erros de validação (`400`) devolvem um objeto com o nome de cada campo inválido e a mensagem correspondente.

Exemplos de erro:

`POST /usuarios` com corpo `{}` → `400`

```json
{
  "perfis": "Informe ao menos um perfil (ADMINISTRADOR, GERENTE, VENDEDOR, CLIENTE ou FORNECEDOR)",
  "nome": "Nome precisa ter valor"
}
```

`POST /vendas` com um cliente sem o perfil `CLIENTE` → `400`

```json
{
  "titulo": "Erro ao salvar Venda",
  "message": "O usuario informado como cliente não possui o perfil CLIENTE"
}
```

`DELETE /usuarios/1` com vendas vinculadas → `409`

```json
{
  "titulo": "Erro ao deletar Usuario",
  "message": "Usuario possui vendas vinculadas"
}
```

`GET /vendas` sem token → `401`

```json
{
  "titulo": "Não autenticado",
  "message": "Informe um token JWT válido no header Authorization (Bearer)"
}
```

`DELETE /servicos/1` com token de `VENDEDOR` → `403`

```json
{
  "titulo": "Acesso negado",
  "message": "Seu perfil não tem permissão para esta operação"
}
```

## HATEOAS (RMM nível 3)

As respostas de GET trazem links para navegar entre os recursos. Os links são montados com Spring HATEOAS, por um adicionador em `modelos/` para cada recurso (`AdicionadorLinkEmpresa`, `AdicionadorLinkUsuario`, `AdicionadorLinkVeiculo` etc.), todos implementando a interface `AdicionadorLink<T>`.

|Recurso|Links no item (`GET /{recurso}/{id}`)|Links na lista (`GET /{recurso}`)|
|---|---|---|
|Empresa|`self`, `empresas`, `endereco`, `usuarios`, `mercadorias`, `servicos`, `vendas`; cada telefone traz o seu `self`|`self` em cada empresa|
|Usuário|`self`, `usuarios`, `empresa`, `endereco`, `mercadorias`, `veiculos`, `vendas`; cada telefone, documento, e-mail e credencial traz o seu `self`|`self` em cada usuário|
|Veículo|`self`, `veiculos`, `proprietario`, `vendas`|`self` em cada veículo|
|Mercadoria|`self`, `mercadorias`, `empresa`, `fornecedor`|`self` em cada mercadoria|
|Serviço|`self`, `servicos`, `empresa`|`self` em cada serviço|
|Venda|`self`, `vendas`, `empresa`, `cliente`, `funcionario`, `veiculo`, `mercadorias`, `servicos`|`self` em cada venda|
|Credencial|`self`, `credenciais`, `usuario`|`self` em cada credencial|
|Documento|`self`, `documentos`, `usuario`|`self` em cada documento|
|E-mail|`self`, `emails`, `usuario`|`self` em cada e-mail|
|Telefone|`self`, `telefones`, `usuario` ou `empresa` (dono do telefone)|`self` em cada telefone|
|Endereço|`self`, `enderecos`|`self` em cada endereço|

Exemplo, `GET /vendas/1` (com `Authorization: Bearer <token>`):

```json
{
  "id": 1,
  "cadastro": "2026-10-25T21:40:40.528+00:00",
  "identificacao": "1234698745",
  "empresa": 1,
  "cliente": 3,
  "funcionario": 1,
  "veiculo": 1,
  "mercadorias": [1],
  "servicos": [1, 2],
  "total": 400.0,
  "_links": {
    "self": { "href": "http://localhost:8080/vendas/1" },
    "vendas": { "href": "http://localhost:8080/vendas" },
    "empresa": { "href": "http://localhost:8080/empresas/1" },
    "cliente": { "href": "http://localhost:8080/usuarios/3" },
    "funcionario": { "href": "http://localhost:8080/usuarios/1" },
    "veiculo": { "href": "http://localhost:8080/veiculos/1" },
    "mercadorias": { "href": "http://localhost:8080/mercadorias/1" },
    "servicos": [
      { "href": "http://localhost:8080/servicos/1" },
      { "href": "http://localhost:8080/servicos/2" }
    ]
  }
}
```

Exemplo, `GET /veiculos/1` (com `Authorization: Bearer <token>`):

```json
{
  "id": 1,
  "tipo": "SUV",
  "modelo": "corolla-cross",
  "placa": "ABC-0000",
  "proprietario": 3,
  "vendas": [1, 2],
  "_links": {
    "self": { "href": "http://localhost:8080/veiculos/1" },
    "veiculos": { "href": "http://localhost:8080/veiculos" },
    "proprietario": { "href": "http://localhost:8080/usuarios/3" },
    "vendas": [
      { "href": "http://localhost:8080/vendas/1" },
      { "href": "http://localhost:8080/vendas/2" }
    ]
  }
}
```

O item individual responde em `application/hal+json`, com os links em `_links`. Na listagem, os links de cada item ficam no campo `links`.

## Modelo de dados

- **Empresa**: razão social, nome fantasia, data de cadastro, endereço (1:1), telefones (1:N), usuários, mercadorias, serviços, vendas
- **Usuario**: nome, nome social, perfis (`ADMINISTRADOR`, `GERENTE`, `VENDEDOR`, `CLIENTE`, `FORNECEDOR`), empresa, endereço (1:1), telefones, documentos, e-mails, credenciais (1:N), mercadorias fornecidas, vendas, veículos
- **Veiculo**: tipo (`HATCH`, `SEDA`, `SUV`, `PICKUP`, `SW`), modelo, placa, proprietário, vendas
- **Mercadoria**: nome, descrição, quantidade, valor, datas de fabricação, validade e cadastro, empresa, fornecedor
- **Servico**: nome, descrição, valor, empresa
- **Venda**: identificação (única), data de cadastro, empresa, cliente, funcionário, veículo, mercadorias, serviços, total (calculado)
- **Credencial** (abstrata): data de criação, último acesso, inativo, usuário
    - **CredencialUsuarioSenha**: nome de usuário (único), senha (BCrypt)
    - **CredencialCodigoBarra**: código (único)
- **Documento**: tipo (`CPF`, `CNPJ`, `RG`, `CNH`, `PASSAPORTE`), data de emissão, número (único), vinculado a um usuário
- **Email**: endereço, vinculado a um usuário
- **Endereco**: estado, cidade, bairro, rua, número, código postal, informações adicionais
- **Telefone**: DDD, número, vinculado a um usuário ou a uma empresa

## Autor

Hugo Perestrelo — Fatec São José dos Campos, DSM.
