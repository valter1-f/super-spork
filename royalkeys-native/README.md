# RoyalKeys — teclado Android nativo (em desenvolvimento)

RoyalKeys é um IME Android implementado em Java (`InputMethodService`). Mantém o nome e o ícone RoyalKeys. As alterações deste projecto ficam isoladas em `royalkeys-native/` e no workflow dedicado `.github/workflows/royalkeys-ci.yml`.

## Utilização e compilação

1. Instala o APK debug publicado como artefacto do workflow dedicado (compilação de depuração, não uma versão assinada para lançamento).
2. Abre RoyalKeys e escolhe **Ativar o teclado**; activa RoyalKeys nas definições Android e depois usa **Escolher teclado actual**.
3. Para personalizar o retorno ao tocar nas teclas, abre **Definições** no teclado ou a aplicação RoyalKeys. Em **Resposta ao toque**, alterna separadamente **Vibração das teclas** e **Som das teclas**. **Intensidade da vibração** oferece Leve, Média e Forte; a escolha fica guardada no dispositivo e aplica-se aos próximos toques. Por predefinição, som e vibração estão desligados, para não activar feedback sem escolha da pessoa.
4. A intensidade usa amplitude da vibração em Android 8 ou posterior. Android 6–7 não permitem amplitude por efeito; nesses dispositivos a aplicação aproxima as opções ajustando a duração breve do toque. Dispositivos sem vibrador não vibram. O interruptor Android de feedback táctil continua a ser respeitado; comportamento e intensidade efectivos podem variar conforme o aparelho e as definições do sistema.
5. O som é um breve tom táctil do fluxo de som de sistema e depende do volume/controlo de som do aparelho.

## Feedback de teclas

Cada activação de tecla efectuada pelo utilizador passa por um único ponto de feedback. A preferência desactivada impede a chamada de feedback correspondente. A vibração usa uma vibração curta (18 ms nas opções Média/Forte em Android 8+) e amplitudes distintas: Leve 45/255, Média 166/255, Forte 255/255. A definição de intensidade é lida quando a tecla é activada, sem escrita de preferências nem reconstrução do teclado por tecla. O som usa um tom curto de baixa intensidade. Estas escolhas destinam-se a dar controlo pessoal; a compilação não demonstra que um modelo específico de telefone produza uma sensação ou volume determinados.

## Verificação e limites

O workflow dedicado extrai `royalkeys-native-project.zip` e executa `gradle assembleDebug` com JDK 17 e Android SDK 35. Sucesso do build comprova apenas compilação. Sem ensaio em aparelho físico/emulador, não se pode confirmar som, vibração, acessibilidade ou comportamento de cada fabricante. O APK de debug não é uma versão de lançamento assinada. Não se inclua uma chave Mistral real no código, ZIP, commit ou artefacto; a chave é introduzida e cifrada localmente no dispositivo.

Application ID `mz.valterfernandomanuessa.royalkeys`; min SDK 23; target/compile SDK 35. Para compilar manualmente, extrai o ZIP e executa `gradle assembleDebug` no directório `RoyalKeys/` com JDK 17 e Android SDK platform 35.
