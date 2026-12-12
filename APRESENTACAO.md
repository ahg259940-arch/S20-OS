# S20 OS + N.E.X.U.S. — apresentação do protótipo

## Resumo executivo

O S20 OS é um aplicativo Android experimental que reúne uma interface de dispositivos e o núcleo local do N.E.X.U.S. em uma única experiência. O núcleo executa dentro do aplicativo, mantém dados localmente e oferece identidade, memória, objetivos, tarefas, projetos e análise. A camada Android oferece descoberta Bluetooth Low Energy e uma tela de diagnóstico USB para a Nike FuelBand original: identifica o dispositivo, solicita permissão e inspeciona interfaces HID, mas ainda não confirmou leitura de relatórios.

O projeto demonstra uma arquitetura funcional de integração e uma base para validação com hardware. A conexão proprietária ao relógio S20 Ultra LS7076, o controle remoto, a sincronização entre telefones e qualquer leitura de firmware, bateria ou atividade da FuelBand ainda precisam de implementação e validação física.

## Fala sugerida (aprox. 1 minuto)

> Hoje eu quero apresentar o S20 OS com o núcleo N.E.X.U.S. integrado. A ideia é reunir, no mesmo aplicativo Android, uma camada de dispositivos e um assistente local que mantém memória, objetivos, tarefas e projetos no próprio aparelho. Já temos o runtime real do N.E.X.U.S. embarcado no app e descoberta de dispositivos Bluetooth. Para a Nike FuelBand, a tela USB identifica o dispositivo, solicita permissão e inspeciona interfaces HID; ainda não confirmou leitura de relatórios, então não afirmamos acesso a firmware, bateria ou atividades. Também definimos limites claros: encontrar um relógio não significa que o protocolo dele esteja integrado, e ainda não enviamos comandos ao LS7076. O próximo passo é validar o protótipo em hardware, documentar esse protocolo e então desenvolver pareamento, sincronização autorizada e os recursos remotos. O que temos hoje é uma base executável e demonstrável para orientar essa próxima fase.

## Demonstração ao vivo (3–5 minutos)

1. Abra o aplicativo e mostre o N.E.X.U.S. como tela inicial. Explique que o runtime e os dados desta instalação são locais.
2. Mostre identidade, memória e objetivos/tarefas na interface N.E.X.U.S.; use dados fictícios para a apresentação.
3. Abra o menu **S20 Connect**, inicie uma busca BLE e explique que a lista mostra anúncios próximos. Não afirme vínculo, sincronização ou suporte ao LS7076.
4. Se houver FuelBand original, telefone Android com USB OTG e adaptador, abra **Nike FuelBand**. Toque em **Atualizar dispositivos USB** e depois em **Autorizar e inspecionar USB HID**. Mostre a identificação e as interfaces HID após conceder permissão; esclareça que isso não lê relatórios nem fornece firmware, bateria ou atividades.
5. Feche mostrando **Bridge** e os módulos remotos como etapas seguintes dependentes de protocolo/receptor.

Se não houver hardware, use o APK em um Android ou emulador compatível para apresentar o núcleo e a navegação. Não simule resultados de leitura ou conexão.

## Estado demonstrável

| Capacidade | Estado atual | Como apresentar |
| --- | --- | --- |
| Runtime N.E.X.U.S. no Android | Integrado; execução local | Demonstrar a interface e dados locais |
| Identidade, memória, objetivos, tarefas e projetos | Núcleo disponível | Usar conteúdo de demonstração, sem dados pessoais |
| Descoberta Bluetooth LE | Implementada no Android, dependente de permissões/hardware | Mostrar dispositivos detectados, sem prometer compatibilidade |
| Nike FuelBand original por USB | Identificação USB, solicitação de permissão e inspeção de interfaces HID; leitura de relatórios não confirmada | Mostrar identificação/interfaces; não alegar leitura de firmware, bateria ou atividade |
| S20 Ultra LS7076 | Protocolo ainda não validado | Descoberta não é conexão funcional |
| Remote Screen, Air Mouse e Air Keyboard | Ainda sem receptor/transporte remoto | Apresentar como próximos módulos |
| PETAL | Proteção parcial de software | Não apresentar como segurança biométrica ou hardware validado |

## Próxima fase recomendada

Priorizar uma sessão de validação com os aparelhos físicos disponíveis: confirmar o modelo e protocolo do LS7076, medir o fluxo USB na FuelBand original, testar permissões e reconexão em versões Android suportadas e definir o modelo de pareamento/autorização antes de sincronizar dados. Depois disso, estimar implementação por capacidade e preparar uma versão assinada de distribuição. A build atual é de demonstração e ainda não é uma versão de produção.

## Material de apresentação

- Página informativa e download: `index.html`.
- Instruções técnicas, instalação e limitações: `README.md`.
- APK debug local após build: `app/build/outputs/apk/debug/app-debug.apk`.
