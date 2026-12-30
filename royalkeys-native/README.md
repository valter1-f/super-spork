# RoyalKeys — teclado Android nativo (em desenvolvimento)

RoyalKeys é um IME Android implementado em Java (`InputMethodService`). O rótulo visível é exactamente **RoyalKeys** e conserva o ícone RoyalKeys. Este projecto não contém Lua, runtime Lua, WebView ou ponte Lua. As alterações ficam limitadas a `royalkeys-native/` e ao workflow `.github/workflows/royalkeys-ci.yml`.

## Utilização e compilação

1. Instala o APK debug publicado como artefacto do workflow dedicado (compilação de depuração, não uma versão assinada para lançamento).
2. Abre RoyalKeys e escolhe **Ativar o teclado** para abrir as definições de teclados do Android; activa RoyalKeys e escolhe **Escolher teclado actual**.
3. Usa o teclado no campo desejado. Estão disponíveis letras QWERTY, números e símbolos, teclado numérico para campos numéricos, teclas de telefone quando o editor indica tipo telefone, símbolos adicionais e emojis.
4. Para usar a área de transferência, toca no botão de opções e escolhe a área de transferência. O histórico local é exibido mesmo sem clip actual; os itens do clipboard do sistema só são consultados ao abrir o painel. A acção de guardar exige texto seleccionado; texto digitado/password não é recolhido nem guardado pelo teclado. O histórico local pode ser limpo nas definições ou no painel.
5. O microfone só é pedido depois de tocar em **Ditado**. O reconhecimento apresenta uma revisão editável antes de inserir. A correcção Mistral é opcional, iniciada por escolha explícita, e apresenta outra revisão antes de inserir.

Para compilar: extrair `royalkeys-native-project.zip` e executar `gradle assembleDebug` em `RoyalKeys/` com JDK 17 e Android SDK platform 35. Application ID: `mz.valterfernandomanuessa.royalkeys`; min SDK 23; target/compile SDK 35. O workflow dedicado extrai esta fonte ZIP e compila o APK.

## Implementado nesta versão-fonte

- IME Android nativo em Java, nome e ícones RoyalKeys, configuração do IME, escolha do teclado actual e instalação/activação através das definições Android.
- QWERTY, linha numérica opcional, maiúsculas/minúsculas em modo automático, minúsculas ou maiúsculas (ciclo na tecla ⇧ e escolha nas definições); números/símbolos básicos e adicionais, teclado de dígitos e disposição telefónica; espaço, emoji adjacente, pontuação, apagar e Enter/ação do editor.
- Controlo local de altura e tamanho das teclas, tema claro/escuro, alto contraste, fila numérica, emojis recentes, vibração e som opcionais; controlos de cursor esquerda/direita e selecção de todo o texto expostos fora de campos seguros.
- Activação por um toque (padrão), dois toques na mesma tecla ou arrastar e soltar: no modo de arrasto, o dedo pode começar numa tecla e a tecla sob o dedo ao soltar é activada. Com exploração tátil do TalkBack activa, deixa a activação de acessibilidade do Android gerir os gestos.
- Teclas de caracteres com rótulos de acessibilidade concisos em português europeu (letras e sinais sem prefixo de acção); controlos auxiliares, como área de transferência e definições, ficam na fila revelada pelo botão de opções.
- Painel de emojis em categorias e até 30 emojis recentes; trata-se de uma lista finita, não de um catálogo Unicode completo.
- Ditado sob acção explícita do utilizador, com idioma inicial Português de Portugal e mais nove idiomas da referência; revisão editável do reconhecimento.
- Gestão de modelo Mistral (consulta dos modelos de chat da conta, selecção ou identificador manual), chave API introduzida pelo utilizador e cifrada por AES-GCM com chave não exportável do Android Keystore, remoção da chave e correcção de texto apenas mediante pedido explícito.
- Campos de palavra-passe de texto normal, texto visível, Web e numéricos ocultam controlos de ditado, clipboard, emoji e configuração, não são enviados para Mistral e não são guardados no histórico. Não há polling de clipboard em segundo plano nem recolha de texto digitado.
- Acesso ao clipboard do sistema apenas quando a pessoa abre o painel; os itens locais anteriores mantêm-se visíveis mesmo se o sistema não apresentar clip. O histórico local suporta dez itens nesta implementação.
- O callback de escrita envia imediatamente `commitText`, sem reconstrução do teclado ou leitura de texto do campo a cada tecla; o estado automático das maiúsculas é mantido em memória e as etiquetas só são actualizadas quando o estado muda. A rede Mistral é iniciada em thread em segundo plano apenas depois de pedido explícito na revisão do ditado. Estas alterações são uma revisão estática, não uma medição de latência ou certificação de acessibilidade.

## Diferenças conhecidas face à referência Lua

Não é paridade completa com `Teclado_Acessivel_Lua_Principal_Final.txt`. Ainda faltam: todos os controlos de edição da referência (por exemplo, desfazer/refazer e outras acções de cursor/seleção); layouts específicos por idioma além de QWERTY, e uma auditoria completa da terminologia/descrições em PT-PT em todos os estados e diálogos. A lista de emojis não cobre todas as sequências/tons/géneros nem futuras versões Unicode. A integração de gestos, selecção, Enter e clipboard varia por aplicação anfitriã e Android. Também não há previsão/autocorrecção local, nem o mesmo fluxo de navegação/estados/ciclo de vida da fonte Lua. Os nomes PT-PT para símbolos cobrem a maioria dos símbolos apresentados, mas não são uma camada completa para todos os caracteres Unicode. O teclado numérico de telefone é mostrado quando o tipo de entrada é reportado pelo editor; aplicações podem não reportar o tipo esperado.

A chave Mistral existe cifrada localmente, mas é necessariamente desencriptada em memória para a chamada HTTPS à API. A chamada remota transmite o texto ditado somente após a escolha da correcção; a utilização depende da chave, conta, modelo, serviço e Internet. Não se inclua uma chave real no código, ZIP, commits ou artefactos.

## Verificação e limites

A fonte empacotada é compilada por `assembleDebug` no workflow GitHub Actions dedicado e o APK debug é publicado como artefacto. O sucesso da compilação comprova apenas que o build terminou. Não prova funcionamento em dispositivo, TalkBack, selecção/cursor, campos seguros, ditado, fornecedor de reconhecimento, clipboard ou Mistral. Não se declara teste físico/emulador nem paridade integral. O APK é debug e não assinado para lançamento.

## Ícone

O ícone RoyalKeys (azul-noite, teclado, coroa dourada e detalhes turquesa) permanece em `assets/royalkeys-icon.svg` e nos recursos `app/src/main/res/`.
