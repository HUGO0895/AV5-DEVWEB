@echo off
rem Sobe o automanager (8080) e os 5 micro-servicos (8081 a 8085), cada um em uma janela.
set RAIZ=%~dp0atvv-autobots-microservico-spring
if not exist "%RAIZ%\automanager" set RAIZ=%~dp0atviv-autobots-microservico-spring
if not exist "%RAIZ%\automanager" echo Nao achei a pasta atvv-autobots-microservico-spring ao lado deste script. & exit /b 1

start "automanager 8080" /D "%RAIZ%\automanager" cmd /k mvnw.cmd spring-boot:run
echo Aguardando o automanager subir...
:espera
timeout /t 3 /nobreak >nul
curl -s -o nul http://localhost:8080/login || goto espera

for %%P in (api-clientes api-funcionarios api-catalogo api-vendas api-veiculos) do (
  start "%%P" /D "%RAIZ%\%%P" cmd /k mvnw.cmd spring-boot:run
)
echo Tudo iniciado. Feche as janelas para encerrar.
