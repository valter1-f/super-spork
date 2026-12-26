# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e é usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui nem executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído até 9e6298f
- Faixa horizontal de miniaturas acessíveis; tocar numa miniatura alterna a pré-visualização, e cada imagem tem uma ação própria de remoção. A remoção ajusta o índice ativo e mantém as URIs restantes. Análise/partilha continuam com URIs originais; não altera os ficheiros. O workflow dedicado passou no run 52014800259 (`assembleDebug`).
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico e Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral cifrada com Android Keystore e migração da chave antiga; carregamento de modelos da conta, escolha manual e requests de chat/análise. A seleção da lista não filtra capacidades de visão sem dados explícitos.
- Histórico local com pesquisa, filtro/favoritos, eliminação individual e exportação CSV/TXT; o resultado mais recente também permanece visível ao mudar de ecrã.
- Catálogo de dez idiomas para idioma de resposta; não equivale à localização integral da interface.
- Modos selecionáveis e guardados: geral, OCR, documento, pessoa, produto/rótulo, cores e comparação. Cada modo acrescenta instruções ao prompt e mantém o idioma de resposta escolhido. Comparação exige pelo menos duas imagens. OCR/documento pedem transcrição fiel e marcam incerteza; documento não implementa multipasso. Modo pessoa limita a descrição a características visuais não sensíveis e proíbe identificação/inferências sensíveis.
- A ação “Partilhar imagem e descrição” envia a URI da imagem selecionada e o texto da descrição juntos por ACTION_SEND, com MIME de imagem e permissão de leitura. Depende do app destinatário suportar texto e anexo de imagem na mesma partilha; a URI mantém acesso dependente da origem.
- Sessões locais de conversa: lista de conversas, abrir/criar, renomear e apagar individualmente; a sessão antiga guardada em `messages` é migrada para uma primeira sessão quando ainda não há sessões guardadas. Acrescentada partilha ACTION_SEND da transcrição textual da sessão atual.
- Correção em f77d953 para os JSONExceptions não tratados de `renameChatSession` e `saveMessages`: o run 52008896775 falhou na compilação; a exceção agora é tratada com aviso e sem sobrescrever dados existentes. O workflow dedicado passou no run 52009832076 em f77d953.
- O incremento de partilha em d7305ab falhou no run 52010206847 por constantes inexistentes em `KeyGenParameterSpec`; foram corrigidas para `KeyProperties.PURPOSE_*` em b984174. O workflow dedicado “Compilar Galeria Android nativa” passou no run 52010594419 para b984174.
- Correção em ffa09fb: `HistoryRepository` oferece adaptadores estáticos compatíveis com o fluxo de histórico da `MainActivity` (carregar, adicionar, apagar e limpar). Os títulos renomeados são guardados no esquema local sem remover os restantes campos; entradas antigas continuam a ser lidas. O workflow dedicado passou no run 52013053424 (`assembleDebug`).
- Incremento em 3ae57b5 acrescentou controlos de rotação de 90° e zoom (1×–3×) à pré-visualização da imagem selecionada, mais reposição. São transformações visuais da `ImageView` apenas: preservam a URI original para análise e partilha, não geram/guardam cópias alteradas. O workflow dedicado passou no run 52014296102.
- A captura externa tenta gravar saída de resolução completa em Android 10+ via `MediaStore.EXTRA_OUTPUT`, com fallback de miniatura quando a app de câmara não preenche a URI. Não testado em dispositivo.
- Em `c0c1adf`, Assistente mostra título da sessão ativa; ditado usa `ACTION_RECOGNIZE_SPEECH`, insere texto editável e não envia automaticamente. A disponibilidade depende do reconhecedor Android instalado.
- Também em `c0c1adf`, pedidos de análise usam `AnalysisMode.buildPrompt()` e comparação exige pelo menos duas imagens. Entradas ACTION_SEND/ACTION_SEND_MULTIPLE processam `EXTRA_STREAM`/`ClipData`, deduplicam URIs e limitam a quatro imagens.
- Em `dae445a`, pedidos de chat enviam no máximo as 20 mensagens mais recentes. A interface avisa que mensagem e contexto recente são enviados à Mistral; mensagens históricas continuam guardadas localmente.
- Builds dedicados aprovados: run 52018482713 para c0c1adf e run 52019308059 para dae445a (`assembleDebug`). Builds confirmam compilação, não execução da interface.

## Lacunas de paridade
- Transformação persistida, rotação aplicada à imagem enviada, recorte e otimização.
- Filtragem de modelos compatíveis com visão, seleção automática, limite diário, cache e retry/backoff.
- Documento multipasso, preparação de imagem, avaliação de nitidez, cancelamento, progresso e streaming.
- Câmara guiada nativa: deteção de rosto/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera e vibração.
- Conversas ainda sem anexos de imagem/contexto visual, prévias/data de sessão, limpar todas, copiar/apagar mensagens individualmente, partilha de áudio ou exportação completa.
- Localização integral em dez idiomas e RTL; a interface permanece principalmente em português. Faltam TTS e definições de consentimento/velocidade, tradução, cache e preferências.
- Definições completas: temas, alto contraste, tamanho da fonte, idioma de interface/voz, vibração, modelo automático, preferências de qualidade/estrutura e reposição seletiva.
- Exportação CSV para ficheiro via seletor do Android (atual é partilha de texto), consultas rápidas, hora e demais fluxos de erro da referência.
- Sem teste em dispositivo, auditoria TalkBack ou revisão funcional completa linha a linha. Não declarar paridade completa nem release.

## Builds e limites
- Workflows dedicados comprovam apenas `assembleDebug`; workflow separado “Compilar APK” não comprova a Galeria.
- As alterações ficam restritas à pasta `galeria-ia/`; os ficheiros e workflows do app de teste não foram modificados.
