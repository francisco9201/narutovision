 @echo off
chcp 65001 >nul
setlocal
title NarutoVision - corrigir JAVA_HOME e rodar

rem ============================================================
rem  NarutoVision: corrige o JAVA_HOME, compila e abre a webcam
rem  Coloque este arquivo DENTRO da pasta narutovision (onde fica
rem  o pom.xml) e de dois cliques nele.
rem ============================================================

cd /d "%~dp0"

if not exist "pom.xml" (
  echo [ERRO] Nao achei o pom.xml nesta pasta.
  echo Coloque este arquivo dentro da pasta narutovision e tente de novo.
  pause
  exit /b 1
)

rem --- Acha o JDK: primeiro o jdk-25 ja confirmado, senao qualquer jdk* ---
set "JDK="
if exist "C:\Program Files\Java\jdk-25\bin\java.exe" set "JDK=C:\Program Files\Java\jdk-25"
if not defined JDK (
  for /d %%D in ("C:\Program Files\Java\jdk*") do set "JDK=%%D"
)
if not defined JDK (
  for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk*") do set "JDK=%%D"
)
if not defined JDK (
  echo [ERRO] Nao achei nenhum JDK em C:\Program Files\Java.
  echo Instale o JDK 17 ou superior e rode este arquivo de novo.
  pause
  exit /b 1
)

echo JDK encontrado: %JDK%
set "JAVA_HOME=%JDK%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

rem --- Corrige o JAVA_HOME de vez para o seu usuario ---
setx JAVA_HOME "%JDK%" >nul
echo JAVA_HOME corrigido para esta sessao e para as proximas.
echo.

echo Versao do Java:
"%JAVA_HOME%\bin\java.exe" -version
if errorlevel 1 (
  echo [ERRO] O java.exe desse JDK nao executou. Me mande uma foto desta tela.
  pause
  exit /b 1
)
echo.

where mvn >nul 2>nul
if errorlevel 1 (
  echo [ERRO] O Maven ^(mvn^) nao foi encontrado no PATH.
  echo Me mande uma foto desta tela que eu te passo o proximo passo.
  pause
  exit /b 1
)

echo Compilando e rodando os testes ^(mvn clean package^)...
echo Isso pode demorar um pouco na primeira vez.
echo.
call mvn clean package
if errorlevel 1 (
  echo.
  echo [ERRO] A compilacao falhou. Role a tela, copie o erro e me mande.
  pause
  exit /b 1
)

echo.
echo Tudo certo. Abrindo o NarutoVision na webcam...
echo Gestos: punho=Taijutsu  1 dedo=Doton  2=Katon  3=Suiton  4=Kage Bunshin  mao aberta=Rasengan
echo Tecla C calibra, ESC fecha.
echo.
"%JAVA_HOME%\bin\java.exe" -jar target\naruto-vision-jar-with-dependencies.jar
if errorlevel 1 (
  echo.
  echo [ERRO] O programa fechou com erro. Copie a mensagem acima e me mande.
  pause
  exit /b 1
)

echo.
echo NarutoVision fechado normalmente.
pause
endlocal
