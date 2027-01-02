# RoyalKeys — teclado Android nativo

RoyalKeys é um IME Android nativo em Java (`InputMethodService`), compilado a partir do projeto deste arquivo ZIP. Requer JDK 17 e Android SDK 35; para gerar um APK de depuração, extraia o ZIP e execute `gradle assembleDebug` na pasta `RoyalKeys/`. Application ID: `mz.valterfernandomanuessa.royalkeys` (min SDK 23).

## Alterações verificadas nesta revisão

- Em Definições, imediatamente abaixo de `Consultar modelos da conta`, `Criar chave API` abre externamente o endereço oficial `https://console.mistral.ai/api-keys` (Chrome, com fallback para o navegador predefinido) e fecha a tela de configuração apenas após o navegador abrir. A chave é criada e copiada pelo próprio Mistral Studio, fora do RoyalKeys; o Studio mostra a chave completa uma única vez, por isso guarde-a antes de sair. O aplicativo não captura a chave nem a envia por este fluxo.

- A correção Mistral envia emojis contextuais apenas quando a opção está activada. A instrução contextual é a orientação exacta acordada, preserva o sentido e os emojis existentes e não fixa exemplos ou quantidades. Desactivada, não se pede a adição de emojis; os emojis originais continuam preservados.
- Traduzir envia o texto completo do campo activo à Mistral sem exigir selecção manual e substitui-o directamente no mesmo campo. Se o campo, texto ou posição do cursor mudar durante o pedido, a tradução é cancelada. Caso o editor não disponibilize o texto completo, não se altera o campo. O idioma-alvo mantém-se nas Definições. Não existe ecrã de revisão, nem aviso de sucesso depois da substituição.
- Os títulos dos painéis são `Área de Transferência`, `Atalhos` e `Palavras do Utilizador`. No histórico, cada item apresenta somente o texto copiado; seu rótulo acessível também é o texto, sem prefixo de acção. A limpeza aparece como `Limpar`. As notas e descrições longas removidas não alteram os controlos nem o armazenamento.
- Nas letras elegíveis, o toque físico curto mantém o clique normal e a pressão longa abre as alternativas sem inserir a base; o gesto cancelado não insere. A activação longa nativa abre a mesma lista e uma acção de acessibilidade `Escolher acento` permite abri-la com exploração por toque, mantendo o clique normal para a letra base.
- As regressões documentadas no projecto e o comportamento de Enter foram preservados. `enter_baseline.txt` contém exactamente o trecho original do método Enter.

## Verificação e limites

`validate_regressions.py` lê o ZIP empacotado (não cópias descompactadas) e verifica a lista completa de 27 entradas, o código e os rótulos. A rotina compara literalmente `enter_baseline.txt` com o método Enter incluído no ZIP. A compilação Android é executada pelo workflow **Build RoyalKeys native Android**.

A validação estática e o build não substituem testes no aparelho. Não houve teste com dispositivo, emulador, TalkBack ou chamada real à Mistral. A activação por pressão longa, acessibilidade, interacção com editores anfitriões e resultado do modelo precisam de validação real nesses ambientes.


Os campos de palavras pessoais e atalhos de texto são apresentados dentro do próprio IME e recebem as teclas do RoyalKeys; não dependem de um segundo teclado do sistema. A selecção longa de acentos insere a variante através da ligação do editor que estiver activa. O comportamento normal de apagar e a implementação do gesto longo de acentos foram preservados. Estas alterações precisam de teste de toque, foco e leitor de ecrã no dispositivo.


O gestor de Palavras do Utilizador mantém um campo de entrada visível e escreve nele pelas teclas do próprio RoyalKeys, sem convocar outro IME do sistema. A criação de atalhos usa dois campos igualmente preparados para receber a escrita do teclado do RoyalKeys, com escolha de campo, inserção na posição do cursor, Guardar e Cancelar. A acentuação envia a variante para o compositor activo, incluindo os campos de edição integrados, sem alterar o gesto de pressão longa. O fluxo normal de apagar e a repetição de pressão longa existentes foram preservados. Estas alterações requerem teste no dispositivo com TalkBack; não foi possível executar o APK no telefone nesta verificação.


## Idioma de escrita (incremento)

A opção independente **Idioma de escrita** mantém a escolha local `writing_locale` e agora oferece Português (Portugal) `pt-PT`, English `en-US`, Español `es-ES`, Français `fr-FR`, Українська `uk-UA`, Bahasa Indonesia `id-ID`, العربية `ar`, हिन्दी `hi-IN`, فارسی `fa-IR`, বাংলা `bn-BD` e ខ្មែរ `km-KH`. A preferência é distinta da interface, do idioma do ditado e do destino Mistral. O serviço de ortografia recebe explicitamente `Locale.forLanguageTag(writingLocale)`; funcionamento das sugestões depende de existir no Android um serviço/dicionário para esse locale.

Esquemas presentes: QWERTY (pt/en/es/id), AZERTY francês, cirílico ucraniano, linhas de letras árabes baseadas no Arabic 101 e persas baseadas no conjunto principal persa; e conjuntos de caracteres Unicode Devanágari, Bengali e Khmer, rotulados como caracteres diretos. A seleção é aplicada ao teclado alfabético normal; filas de símbolos, dígitos e telefone continuam a usar os seus modos próprios. Árabe/Persa usam direção RTL nas filas alfabéticas. Shift/capitalização é relevante para alfabetos latinos/cirílico; nos alfabetos sem caixa não altera os caracteres. As teclas enviam o conteúdo Unicode seleccionado através do caminho de commit de texto já existente. Em Hindi/Bengali/Khmer, matras e sinais são caracteres directos: Android/editor pode exibir combinações, mas o RoyalKeys não implementa composição de grafemas, regras de ordem, conjunctos, reph, teclas mortas, transliteração, nem uma reprodução certificada do layout padrão completo. As filas são conjuntos compactos para escrita, não layouts completos de PC; Arabic 101/Persian são baseados em layouts conhecidos, e os demais não são declarados layouts padrão. Não se afirma suporte avançado de IME para scripts complexos.

A validação é estática e o build é delegado ao workflow. Não houve validação em dispositivo, emulador ou com TalkBack.



## Localização da interface PT/EN

O idioma da interface é independente e fica guardado em `ui_language` (catálogo completo limitado a Português e English). O seletor aparece nas Definições e atualiza imediatamente o contexto de Definições e os controlos/painéis acionados pela barra superior: tradução, área de transferência, atalhos de texto e palavras pessoais. Textos, avisos, rótulos de acessibilidade e controlos desses fluxos estão localizados; a recriação da tela preserva rascunhos e preferências. Não modifica `writing_locale`, `speech_locale` ou `translation_target_language`, e não remove dados. As listas de opções de escrita nas Definições também acompanham PT/EN.

As letras, fileiras de teclas, símbolos e layouts não são traduzidos: continuam sob `writing_locale`. O painel de categorias de emoji é aberto pelo botão da barra inferior, fora do escopo solicitado de opções acima do teclado; por isso os nomes das categorias permanecem em Português. As frases do ciclo de ditado são localizadas; os valores de locale usados internamente permanecem intactos.

`validate_regressions.py` valida o ZIP empacotado, os recursos PT/EN, a visibilidade e persistência do seletor, escopo das traduções, independência das preferências e regressões previamente cobertas. Isto é validação estática. Não houve teste em dispositivo/emulador, TalkBack ou serviço de voz.


### Revisão de avisos e erros PT/EN

Os caminhos de inserção de ditado e correção Mistral agora obtêm os avisos sobre campo perdido, texto vazio, modelo/chave indisponível e falha de correção de recursos localizados. Os retornos fixos da função de erros do reconhecimento de voz também usam recursos PT/EN. A verificação de regressão bloqueia as frases portuguesas antigas nesses caminhos e valida que todos os IDs adicionados existem nos dois catálogos.


### Avisos do ditado e da tradução

Os avisos de erro existentes são mantidos. Não há anúncio de início do ditado nem aviso de conclusão após a tradução; o aviso de início da tradução também foi retirado.


### Anúncios de erro do ditado

Os erros devolvidos pelo reconhecedor de voz e as falhas ao iniciar o reconhecimento são anunciados com a mensagem correspondente, salvo em campos seguros. O código não anuncia o início do ditado nem o sucesso da tradução.


## Idiomas de interface e anúncios de erro

A seleção independente de interface oferece Português, English, Español, Français, العربية, हिन्दी, বাংলা, ខ្មែរ, فارسی, Bahasa Indonesia e Українська. A interface cobre as Definições, opções superiores, painéis de área de transferência/atalhos/palavras pessoais, descrições de acessibilidade e avisos fixos dos fluxos cobertos. Textos de dados escritos pelo utilizador, conteúdo da área de transferência e modelos Mistral não são traduzidos. Teclas/layouts continuam a seguir writing_locale; categorias de emoji permanecem fora do escopo acordado.

Os erros retornados pelo reconhecimento de voz e a falha ao iniciar o reconhecedor são anunciados; os erros existentes de ditado/correção e tradução são mantidos. Não há anúncio de início do ditado, início da tradução ou sucesso da tradução. Idioma da interface não altera idioma de escrita, ditado ou destino de tradução. Árabe e persa usam a direção de leitura do locale nos ecrãs e painéis programáticos.

A validação estática confere recursos ativos resolvidos para todos os locales, XML, regressões de Enter e os caminhos de erro. Ainda não houve teste em dispositivo ou TalkBack; builds devem ser confirmados nos workflows antes de entregar para teste.
