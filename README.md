# NarutoVision 2.0

Aplicação Java orientada a objetos que usa a webcam e visão computacional
(OpenCV) para reconhecer gestos de mão (0 a 5 dedos) e disparar efeitos
visuais de "jutsu" em tempo real, com partículas, glow e anéis de choque
gerados proceduralmente — sem nenhuma imagem externa.

## Como funciona

```
Webcam -> espelho -> deteccao de pele (YCrCb) -> maior contorno valido
       -> convex hull + convexity defects -> contagem de dedos
       -> suavizacao temporal (moda + histerese)
       -> confirmacao por frames estaveis + cooldown
       -> efeito de particulas por elemento + HUD
```

## Gestos -> Jutsus

| Gesto | Jutsu | Efeito |
|---|---|---|
| Punho fechado (0) | Taijutsu: Shishi Rendan | impacto, faíscas e anéis de choque |
| 1 dedo | Doton: Doryuheki | fragmentos de terra subindo com gravidade |
| 2 dedos | Katon: Gokakyu no Jutsu | chamas ascendentes laranja/amarelas |
| 3 dedos | Suiton: Suiryudan no Jutsu | vórtice de gotas azuis orbitando |
| 4 dedos | Kage Bunshin no Jutsu | fumaça de invocação e clones translúcidos |
| Mão aberta (5) | Rasengan | espiral de energia girando com núcleo pulsante |

Mantenha o gesto parado até a barra verde encher para confirmar.

## Requisitos e como rodar

- Java 17+ e Maven 3.8+; uma webcam.
- Não é preciso instalar o OpenCV: a dependência `org.openpnp:opencv`
  traz os binários nativos para Windows/Linux/macOS.

```bash
mvn test          # testes unitarios da logica pura
mvn clean package
java -jar target/naruto-vision-jar-with-dependencies.jar
# ou, durante o desenvolvimento:
mvn exec:java
```

## Teclas

| Tecla | Ação |
|---|---|
| ESC ou Q | sair |
| D | liga/desliga debug (máscara de pele no canto) |
| C | calibrar: coloque a palma no centro da tela e aperte C |
| M | liga/desliga espelho |
| ESPAÇO | pausar/retomar |

## Configuração

Copie `narutovision.properties.example` para `narutovision.properties` ou
passe argumentos, ex.:
`java -jar ... --camera.index=1 --gesture.confirmFrames=8 --debug`

Opções: índice/resolução da câmera, frames de confirmação, janela de
suavização, cooldown, duração do efeito, espelho, debug e faixa de área
aceita para a mão.

## Arquitetura

```
src/main/java/com/narutovision/
├── config/   AppConfig (properties + args, imutavel)
├── capture/  FrameSource (interface) e WebcamCapture
├── vision/   HandDetector (Strategy), SkinSegmentationHandDetector, DetectedHand
├── gesture/  HandGesture, GestureSmoother (moda + histerese)
├── jutsu/    Jutsu, Element, JutsuRegistry, JutsuActivation (relogio injetavel)
├── render/   EffectRenderer, JutsuEffectRenderer, Particle/System, HudRenderer
└── app/      Main (bootstrap com injecao manual de dependencias)
```

Princípios aplicados:

- **Strategy**: detector e renderer são interfaces; dá para trocar a
  segmentação de pele por MediaPipe/CNN, ou o efeito por outro, sem tocar
  no restante.
- **Open/Closed**: novo jutsu = registrar no `JutsuRegistry` + um emissor
  de partículas no mapa de elementos. O núcleo não muda.
- **Responsabilidade única**: captura, visão, gesto, ativação, efeito e HUD
  são camadas separadas, sem estado global.
- **Testabilidade**: ativação, suavização, registro e config são lógica
  pura com testes JUnit 5; o relógio da ativação é injetável.

## O que foi corrigido/melhorado na reestruturação

- **Interação**: HUD com gesto atual, FPS, barra de progresso de
  confirmação, cooldown visível, instruções e mensagens de erro claras
  (câmera não encontrada, câmera que para de enviar imagens); janela
  redimensionável; teclas de debug, calibração, espelho e pausa.
- **Visão**: suavização temporal elimina o tremor da contagem; defeitos de
  convexidade filtrados por profundidade e ângulo reduzem dedos fantasma;
  contornos fora da faixa de área são rejeitados; calibração adaptativa
  amostra a pele do usuário (tecla C) em vez de limiar fixo; quando a mão
  some, o gesto é limpo na hora (sem gesto fantasma).
- **Memória nativa**: todos os `Mat` temporários são liberados a cada
  frame; `DetectedHand` não segura objetos nativos.
- **Efeitos**: sistema de partículas com física (gravidade, arrasto, fade)
  por elemento, glow por blur + blending aditivo, anéis de choque e núcleo
  pulsante, tudo procedural.

## Limitações e próximos passos

- A segmentação por cor de pele é sensível a iluminação e fundo com tons
  parecidos. Calibre com C e prefira fundo contrastante.
- A contagem de dedos é uma heurística geométrica, não reconhecimento dos
  selos de mão do anime.
- Evoluções naturais: trocar `HandDetector` por MediaPipe Hands; reconhecer
  sequências de selos guardando histórico de gestos confirmados; gravar
  GIF/vídeo do efeito para portfólio.
