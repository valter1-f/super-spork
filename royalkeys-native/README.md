# RoyalKeys — teclado Android nativo (em desenvolvimento)

RoyalKeys é um IME Android nativo em Java (`InputMethodService`). O nome e o ícone RoyalKeys foram mantidos. O projecto não usa Lua nem WebView. As alterações desta revisão limitam-se a `royalkeys-native/` e ao workflow dedicado `.github/workflows/royalkeys-ci.yml`.

## Utilização e compilação

1. Instala o APK de depuração publicado pelo workflow dedicado; não é uma versão assinada para lançamento.
2. Abre RoyalKeys, activa-o nas definições de teclados Android e escolhe-o como teclado actual.
3. Usa QWERTY, números/símbolos, dígitos em campos numéricos, o teclado de telefone quando indicado pela aplicação e emojis.
4. A fila superior mantém o controlo de opções acima da zona de Q e o microfone fixo à direita, acima de P. A fila própria das opções não desloca estes controlos. O modo ecrã inteiro do IME está desactivado para evitar que a área do teclado ocupe o ecrã todo.
5. A altura compacta inicial das teclas é 44 dp; em Definições pode seleccionar 44, 49, 58 ou 68 dp. A fila inferior, da esquerda para a direita, apresenta a tecla de números/símbolos, vírgula, emoji, espaço, ponto final e Enter. O Enter executa a acção do editor quando disponível ou insere uma nova linha. O apagar permanece na última fila de letras/números.
6. **Ortografia** está activada por predefinição e pode ser alternada nas Definições. As sugestões são consultadas através do serviço de verificação ortográfica instalado no Android (`SpellCheckerSession`), com preferência de localidade Português de Portugal. Os resultados dependem do serviço e dos dicionários disponíveis no dispositivo; se não houver serviço ou candidatos, a escrita continua normalmente. Tocar numa sugestão substitui a palavra activa no cursor. Não existe dicionário próprio completo, serviço de rede de ortografia nem sublinhado de erros nesta implementação.
7. A capitalização automática só propõe maiúscula no início do texto ou após pontuação terminal e espaços, e apenas quando o cursor está no fim sem selecção. A edição no meio do texto não acciona essa capitalização. O modo automático, minúsculas e maiúsculas são mantidos.
8. O ditado só começa após pedido explícito e mostra uma revisão editável. A correcção Mistral é opcional e só envia o texto após escolha explícita; quando a correcção Mistral termina, o campo de revisão do próprio teclado anuncia o texto corrigido por acessibilidade Android/TalkBack; só depois, e apenas ao tocar em “Inserir correção”, o texto é enviado separadamente ao campo da aplicação anfitriã.

Para compilar localmente: extrair `royalkeys-native-project.zip` e executar `gradle assembleDebug` em `RoyalKeys/`, com JDK 17 e Android SDK platform 35. Application ID `mz.valterfernandomanuessa.royalkeys`; min SDK 23; target/compile SDK 35. O workflow dedicado compila esta mesma fonte ZIP.

## Privacidade e limites

Campos de palavra-passe e campos que assinalam `NO_SUGGESTIONS`/`NO_PERSONALIZED_LEARNING` escondem controlos de ditado, clipboard, emoji e opções; não usam Mistral nem SpellCheckerSession. O teclado não recolhe o texto digitado para Mistral. Ditado, clipboard e correcção Mistral continuam dependentes de acção explícita. A chave Mistral fica cifrada localmente por AES-GCM/Android Keystore; é desencriptada em memória para a chamada HTTPS. Não incluir chaves reais no código, ZIP ou artefactos.

A chamada de entrada confirma `commitText` sem reconstruir as teclas a cada toque; o feedback é invocado uma vez no callback de activação, não grava preferências por tecla. A verificação ortográfica é agendada com atraso curto e executada pelo serviço Android; não foi medida latência nem testado comportamento em aparelho; a emissão do anúncio e a inserção separada foram conferidas no código, mas o comportamento audível precisa de validação num dispositivo com TalkBack. A disponibilidade de sugestões, idiomas suportados, TalkBack e interacção com a aplicação anfitriã variam por Android/dispositivo. Não se declara teste físico/emulador. O APK do workflow é de depuração e não está assinado para lançamento.

## Diferenças e ícone

Esta versão não tem um dicionário próprio abrangente nem sublinhado de palavras incorrectas; a API pública de sessão de ortografia fornece sugestões de texto, e o fornecedor/disponibilidade dependem do Android. A lista de emojis é finita e pode não incluir todas as sequências Unicode. A tecla Enter e o clipboard podem comportar-se de modo diferente conforme a aplicação anfitriã. O ícone RoyalKeys original permanece nos recursos Android e em `assets/royalkeys-icon.svg`.
