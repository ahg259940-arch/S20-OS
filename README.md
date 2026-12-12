# S20 OS 1.0

Instruções para publicar o APK como GitHub Release e habilitar o site no GitHub Pages: [PUBLICACAO.md](PUBLICACAO.md).

Para apresentar o estado do produto a uma empresa, consulte [APRESENTACAO.md](APRESENTACAO.md), que reúne resumo executivo, fala sugerida, roteiro de demonstração e capacidades já verificáveis.

Aplicativo Android nativo em Kotlin e Jetpack Compose, criado como companheiro experimental para o smartwatch S20 Ultra LS7076. O app mantém os módulos S20 e incorpora o runtime real do projeto N.E.X.U.S. para identidade, análise local, memória, objetivos, tarefas e proteção PETAL. A comunicação proprietária com o relógio ainda depende da identificação do protocolo.

## Requisitos e compilação

- JDK 17 e Gradle 8.11.1, compatíveis com o Android Gradle Plugin 8.9.2.
- Android SDK Platform 35, Build Tools 35.0.0, NDK 28.2.13676358 e CMake 3.22.1.
- Android 8.0 (API 26) ou superior para instalar o app.
- A compilação baixa o Node Mobile 24.22.1-0 de uma URL fixa e verifica o SHA-256 antes de compilar as bibliotecas nativas.

Compile localmente com `gradle assembleDebug`. A compilação requer acesso de rede para obter o runtime Node Mobile fixado; o APK de depuração será gerado em `app/build/outputs/apk/debug/app-debug.apk`. O workflow `.github/workflows/android.yml` testa os módulos integrados, compila o APK e executa o teste instrumentado em emulador. A publicação de um Release permanece em workflow separado, acionado manualmente.

## Módulos

- **N.E.X.U.S. central:** abre como experiência principal do aplicativo e concentra identidade, análise local, memória, objetivos, tarefas, projetos e PETAL.
- **S20 Home:** painel de estado e atalhos para as capacidades do dispositivo.
- **S20 AI:** respostas locais básicas para ajuda, Bluetooth/conexão e hora. Não chama serviços online.
- **S20 Connect:** busca BLE com as APIs Android e permissões solicitadas em tempo de execução. Resultados são dispositivos detectados; não representam vínculo ou conexão.
- **S20 Bridge:** estrutura visual de estado; não envia mensagens até o protocolo LS7076 ser conhecido.
- **Remote Screen:** apresenta os requisitos para uma futura implementação com MediaProjection e receptor compatível; espelhamento não implementado.
- **Air Mouse:** controles remotos identificados como pendentes até existir receptor compatível e protocolo documentado; nenhum comando simulado é enviado.
- **Air Keyboard:** rascunho de texto local; envio remoto ainda pendente.
- **Apps:** lista navegável dos módulos.
- **Settings:** versão, tema, dados Android e estado informativo dos serviços.
- **Integração S20 OS + N.E.X.U.S.:** o núcleo CommonJS roda no processo Android via Node Mobile e a interface real do N.E.X.U.S. abre na WebView local. O S20 Connect e as demais capacidades Android continuam acessíveis pela navegação do aplicativo.

## Experiência integrada S20 OS + N.E.X.U.S.

O aplicativo abre no N.E.X.U.S. e mantém o S20 OS como camada de recursos Android. A navegação do mesmo app dá acesso ao N.E.X.U.S., descoberta BLE, diagnóstico da FuelBand por USB, configurações e aos módulos que ainda aguardam implementação. A meta é que o N.E.X.U.S. seja a interface e o contexto comum dos aparelhos compatíveis, com cada integração aparecendo como capacidade real no núcleo; abrir telas e encontrar dispositivos, por si só, não significa que eles compartilhem dados ou comandos.

Hoje o núcleo N.E.X.U.S. e seus dados locais rodam dentro do APK Android, então essa instância funciona sem depender de um servidor externo. O estado de BLE/LS7076 ainda não é sincronizado com a memória do N.E.X.U.S. Para a FuelBand, a tela identifica o dispositivo USB, solicita autorização Android e inspeciona interfaces HID; a leitura de relatórios ainda não foi confirmada. Portanto, não há leitura de firmware, bateria ou atividade implementada/confirmada. A pulseira não executa o aplicativo: precisa de um telefone Android host com USB OTG, cabo/adaptador compatível e autorização USB. O app Android pode ser instalado em aparelhos Nexus com Android 8 ou superior, mas a compilação e instalação precisam ser validadas em cada modelo real.

Para transformar a experiência em extensão entre celulares sem Bluetooth, o próximo transporte é Wi‑Fi/rede local com pareamento autenticado, autorização por aparelho, contrato de dados compartilhados e reconexão. Isso pode ligar dois celulares compatíveis quando ambos estiverem na rede, mas não substitui o rádio do acessório: se o LS7076 só oferecer BLE, ele não poderá ser controlado com o Bluetooth dele desligado. A FuelBand usa cabo/USB OTG no telefone host. Não se deve tratar dispositivos encontrados por BLE/USB como confiáveis nem apresentar sincronização enquanto o transporte e o protocolo não existirem.

### Como usar o que já está disponível

1. Instale o APK em um Android 8 ou superior e abra **N.E.X.U.S.** para iniciar o núcleo local.
2. Use o menu do mesmo aplicativo para acessar **S20 Connect** e procurar dispositivos BLE. O resultado é descoberta; não confirma protocolo ou sincronização com o LS7076.
3. Para a Nike FuelBand, use um telefone com USB OTG, conecte a pulseira e abra **Nike FuelBand**. Toque em **Atualizar dispositivos USB** para ver os dispositivos e em **Autorizar e inspecionar USB HID** para solicitar permissão e inspecionar as interfaces. Isso não lê relatórios nem confirma acesso a firmware, bateria ou atividade.
4. Os módulos Remote Screen, Air Mouse, Air Keyboard e Bridge mostram seus limites enquanto o receptor/protocolo necessário não estiver disponível.

O código integrado em `nexus-runtime-source/` vem do repositório N.E.X.U.S. no commit `0413a88ea2a0637f53989f2427b37c012f97bd6b`. O Gradle copia o core JavaScript, a interface e os módulos de identidade, memória, objetivos/tarefas, PETAL e Minecraft para os assets do APK. A identidade N.E.X.U.S. e suas APIs permanecem separadas dos composables do S20 OS.

O runtime abre somente em `127.0.0.1:4318`. O app gera um token aleatório por instalação para proteger a API local. Dados são gravados em JSON no armazenamento privado do app, escopados por usuário/universo; eles não são cifrados em repouso. O app desativa backup Android padrão. A WebView bloqueia acesso a arquivos e navegação fora da origem local.

O gateway `/api/minecraft/agent/observations` permanece indisponível: o servidor do commit de origem referencia `minecraft/agent-gateway.js`, mas o arquivo não existe. A cópia integrada responde explicitamente com HTTP 503 para essa rota. O módulo Minecraft disponível consulta status Java/Bedrock e salva configurações; ele não controla mundos. A varredura BLE do S20 também continua separada: o N.E.X.U.S. ainda não recebe dispositivos, executa comandos do relógio nem sincroniza memória com relógio ou outros aparelhos.

PETAL informa o estado parcial documentado pelo próprio projeto. Não há biometria, Keystore integrado, hardware PETAL, aprovação humana confiável, criptografia dos dados operacionais ou execução de ações sensíveis. Os SDKs OpenAI/Gemini também não são empacotados no APK nesta etapa; o processamento local funciona e não chama provedores externos por padrão.

Valide o núcleo copiado sem tocar nos dados do app com `node --test tests/nexus-runtime.integration.test.js`. O teste usa uma cópia temporária e verifica identidade, memória, objetivos, tarefas e limites PETAL. O teste Android instrumentado exercita a inicialização do runtime e a proteção por token.

## Nike FuelBand por USB

A tela reconhece a identificação USB `VID 11AC / PID 6565`, solicita a autorização Android e inspeciona as interfaces e endpoints expostos, filtrando interfaces HID. A versão atual ainda não confirmou a leitura de relatórios HID: não lê nem apresenta firmware, bateria ou dados de atividade. A documentação Android de USB host descreve o fluxo de autorização do usuário e acesso ao dispositivo.

O fluxo precisa ser validado com a pulseira física, cabo OTG e permissões reais; FuelBand SE não foi validada. A inspeção de interfaces não comprova comunicação de dados e não envia comandos à pulseira. USB não cria uma ponte de rede nem sincroniza dados com outros celulares.

## Bluetooth e protocolo LS7076

No Android 12 ou posterior o app pede `BLUETOOTH_SCAN` e `BLUETOOTH_CONNECT`; em versões anteriores pede localização precisa para descoberta. A busca usa Bluetooth LE e termina após 15 segundos. O sistema pode exigir Bluetooth ligado e autorização do usuário. O log diagnóstico BLE é opcional para o fluxo e fica cifrado com AES-GCM usando uma chave Android Keystore; valores brutos lidos de características também podem ser registrados nesse log local.

Ainda não há documentação verificada do protocolo de aplicação do LS7076, UUIDs de serviço/características, formato de mensagens ou fluxo de pareamento. Portanto, a versão 1.0 não tenta emparelhar ou enviar comandos, nem apresenta conexão simulada. Para completar o Bridge é necessário capturar/obter a especificação de comunicação do relógio e validar o fluxo em hardware real.

## Estrutura

```text
app/src/main/AndroidManifest.xml
app/src/main/java/com/s20os/app/MainActivity.kt
app/src/main/java/com/s20os/app/NexusRuntime.kt
app/src/main/cpp/nexus_node.cpp
nexus-runtime-source/
app/src/main/res/drawable/ic_launcher.xml
app/build.gradle.kts
.github/workflows/android.yml
```

## Validação

O fluxo automatizado compila o APK de debug com Android SDK 35. Teste a descoberta em um telefone Android físico com Bluetooth LE e valide qualquer integração com o LS7076 real; emuladores podem não oferecer Bluetooth utilizável. Não há ainda teste instrumentado que valide o protocolo do relógio.

Para instalar em um telefone conectado com depuração USB autorizada, use `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Abra **S20 OS** e use **S20 Connect → Procurar** para descobrir dispositivos próximos; confirme o nome e o endereço antes de conectar. Conectar só permite explorar serviços e características GATT. O app não pareia nem envia comandos proprietários ao LS7076 nesta versão.
