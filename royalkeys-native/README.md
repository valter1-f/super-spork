# RoyalKeys — teclado Android nativo

RoyalKeys é um IME Android nativo em Java (`InputMethodService`), compilado a partir do projeto deste arquivo ZIP. Requer JDK 17 e Android SDK 35; para gerar um APK de depuração, extraia o ZIP e execute `gradle assembleDebug` na pasta `RoyalKeys/`. Application ID: `mz.valterfernandomanuessa.royalkeys` (min SDK 23).

## Alterações verificadas nesta revisão

- A correção Mistral envia emojis contextuais apenas quando a opção está activada. A instrução contextual é a orientação exacta acordada, preserva o sentido e os emojis existentes e não fixa exemplos ou quantidades. Desactivada, não se pede a adição de emojis; os emojis originais continuam preservados.
- Traduzir envia o texto completo do campo activo à Mistral sem exigir selecção manual e substitui-o directamente no mesmo campo. Se o campo, texto ou posição do cursor mudar durante o pedido, a tradução é cancelada. Caso o editor não disponibilize o texto completo, não se altera o campo. O idioma-alvo mantém-se nas Definições. Não existe ecrã de revisão.
- Os títulos dos painéis são `Área de Transferência`, `Atalhos` e `Palavras do Utilizador`. No histórico, cada item apresenta somente o texto copiado; seu rótulo acessível também é o texto, sem prefixo de acção. A limpeza aparece como `Limpar`. As notas e descrições longas removidas não alteram os controlos nem o armazenamento.
- Nas letras elegíveis, o toque físico curto mantém o clique normal e a pressão longa abre as alternativas sem inserir a base; o gesto cancelado não insere. A activação longa nativa abre a mesma lista e uma acção de acessibilidade `Escolher acento` permite abri-la com exploração por toque, mantendo o clique normal para a letra base.
- Ao pressionar Espaço, a correcção automática usa o SpellChecker do Android apenas com estado de editor e selecção ainda válidos. Termos colados a conteúdo anterior não são corrigidos; quando não há uma sugestão utilizável, o espaço literal é inserido. O pedido pendente também tem limite temporal e fallback de espaço.
- As regressões documentadas no projecto e o comportamento de Enter foram preservados. `enter_baseline.txt` contém exactamente o trecho original do método Enter.

## Verificação e limites

`validate_regressions.py` lê o ZIP publicado (não cópias descompactadas) e verifica a lista completa de 25 entradas, o código e os rótulos. A rotina compara literalmente `enter_baseline.txt` com o método Enter incluído no ZIP. A compilação Android é executada pelo workflow **Build RoyalKeys native Android**.

A validação estática e o build não substituem testes no aparelho. Não houve teste com dispositivo, emulador, TalkBack ou chamada real à Mistral. A activação por pressão longa, acessibilidade, interacção com editores anfitriões e resultado do modelo precisam de validação real nesses ambientes.


Nesta revisão, a acentuação foi apresentada numa janela que não toma o foco do IME; “Traduzir” permanece visível na fila de opções, e a inclusão de palavra pessoal usa um campo de composição no próprio teclado para evitar que uma caixa de diálogo externa o feche. Avisos de abertura e resultado foram restaurados de forma concisa, e a acção de guardar texto seleccionado no histórico foi removida. As interacções de acentos e TalkBack não foram testadas num aparelho.


A tradução manual usa o conteúdo completo do campo de texto activo, sem exigir selecção: ao tocar em “Traduzir”, o RoyalKeys envia esse texto e substitui-o pela tradução apenas se a mesma ligação, texto e posição de cursor ainda estiverem activos. Campos onde o Android não expõe o texto completo não são alterados.
