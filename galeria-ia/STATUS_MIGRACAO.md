# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e é usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui nem executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído até 77ec114 + faixa de imagens pendente
- Faixa horizontal de miniaturas acessíveis; tocar numa miniatura alterna a pré-visualização, e cada imagem tem uma ação própria de remoção. A remoção ajusta o índice ativo e mantém as URIs restantes. Análise/partilha continuam com URIs originais; não altera os ficheiros.
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico e Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral cifrada com Android Keystore e migração da chave antiga; carregamento de modelos da conta, escolha manual e requests de chat/análise. A seleção da lista não filtra capacidades de visão sem dados explícitos.
- Histórico local com pesquisa, filtro/favoritos, eliminação individual e exportação CSV/TXT; o resultado mais recente também permanece visível ao mudar de ecrã.
- Catálogo de dez idiomas para idioma de resposta; não equivale à localização integral da interface.
- Modos selecionáveis e guardados: geral, OCR, documento, pessoa, produto/rótulo, cores e comparação. Cada modo acrescenta instruções ao prompt e mantém o idioma de resposta escolhido. Comparação exige pelo menos duas imagens. OCR/documento pedem transcrição fiel e marcam incerteza; documento não implementa multipasso. Modo pessoa limita a descrição a características visuais não sensíveis e proíbe identificação/inferências sensíveis.
- A ação “Partilhar imagem e descrição” envia a URI da imagem selecionada e o texto da descrição juntos por ACTION_SEND, com MIME de imagem e permissão de leitura. Depende do app destinatário suportar texto e anexo de imagem na mesma partilha; a URI mantém acesso dependente da origem.
- Sessões locais de conversa: lista de conversas, abrir/criar, renomear e apagar individualmente; as mensagens são limitadas às 20 mais recentes por sessão. A sessão antiga guardada em `messages` é migrada para uma primeira sessão quando ainda não há sessões guardadas. Acrescentada partilha ACTION_SEND da transcrição textual da sessão atual.
- Correção em f77d953 para os JSONExceptions não tratados de `renameChatSession` e `saveMessages`: o run 52008896775 falhou na compilação; a exceção agora é tratada com aviso e sem sobrescrever dados existentes. O workflow dedicado passou no run 52009832076 em f77d953.
- O incremento de partilha em d7305ab falhou no run 52010206847 por constantes inexistentes em `KeyGenParameterSpec`; foram corrigidas para `KeyProperties.PURPOSE_*` em b984174. O workflow dedicado “Compilar Galeria Android nativa” passou no run 52010594419 para b984174. (O mesmo primeiro incremento também passou o run 52010053193 em f2e437d, antes da partilha.)
- Correção em ffa09fb: `HistoryRepository` oferece adaptadores estáticos compatíveis com o fluxo de histórico da `MainActivity` (carregar, adicionar, apagar e limpar). Os títulos renomeados são guardados no esquema local sem remover os restantes campos; entradas antigas continuam a ser lidas. O workflow dedicado “Compilar Galeria Android nativa” passou no run 52013053424 (`assembleDebug`).
- Incremento em 3ae57b5 acrescentou controlos de rotação de 90° e zoom (1×–3×) à pré-visualização da imagem selecionada, mais reposição. São transformações visuais da `ImageView` apenas: preservam a URI original para análise e partilha, não geram/guardam cópias alteradas, e o estado repõe ao selecionar, capturar ou remover imagens. Os rótulos/avisos indicam que a imagem original permanece intacta.
- A captura externa foi alterada anteriormente para tentar gravar a saída de resolução completa em Android 10+ via `MediaStore.EXTRA_OUTPUT`, mantendo fallback de miniatura quando a aplicação de câmara não preenche a URI. Isto não foi testado em dispositivo; não se afirma que todas as câmaras devolvam resolução completa.
- O workflow separado “Compilar APK” não é evidência do build da Galeria. Builds verdes provam compilação, não execução, preservação de dados em dispositivo, funcionamento em todos os destinatários de partilha, qualidade de respostas ou acessibilidade em dispositivo.

## Lacunas de paridade (a implementar/verificar)
- As ferramentas de rotação/zoom atuais só afetam a pré-visualização; transformação persistida, rotação aplicada à cópia enviada, recorte e otimização continuam não implementados.
- A lista Mistral não é filtrada por suporte a visão; os dados/capacidades necessários não foram confirmados. Sem seleção automática, limite diário, cache ou retry.
- Documento multipasso, captura de texto, tamanho configurável da descrição, preparação de imagem, rotação/recorte/zoom persistentes ou aplicados ao envio, análise de nitidez, cancelamento, progresso e streaming.
- Câmara nativa guiada: detecção de face/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera, vibração, salvamento e ciclo de atividade.
- Sessões de chat ainda não incluem anexos de imagens/contexto visual, prévias/data de sessão, limpeza de todas as sessões, cópia/eliminação de mensagens ou exportação.
- Localização completa em dez idiomas e RTL; atualmente a interface permanece principalmente em português. Fala/ditado, consentimento/velocidade TTS e traduções também não foram migrados.
- Definições completas: tema claro/escuro/alto contraste, tamanho da fonte, idioma de interface/voz, vibração, cache, modelo automático, preferências de estrutura/qualidade e reset preservando dados.
- Consultas rápidas, hora, tradução, guardar/exportar descrição com imagem e demais fluxos de erro e preferências da referência.
- Nenhum teste em dispositivo, auditoria TalkBack ou revisão funcional linha a linha de toda a referência foi feito. Não marcar como paridade completa nem release.

## Build / workflow dedicado
- O incremento da faixa de miniaturas e remoção individual foi commitado no ficheiro Java da Galeria; run de CI dedicado ainda não confirmado nesta atualização.
- O primeiro commit do incremento, 3ae57b5, falhou no run 52013833272 porque a callback `refresh` de histórico era capturada antes da inicialização; o log do workflow confirmou quatro erros de compilação relacionados.
- Corrigida a inicialização da callback em 77ec114. O workflow dedicado “Compilar Galeria Android nativa” passou no run 52014296102 (`assembleDebug`). Isso verifica compilação, não execução da interface.
- A câmera com saída `MediaStore.EXTRA_OUTPUT` continua não testada em aparelho. Não foi executada auditoria TalkBack nem revisão funcional linha a linha; esta migração permanece incompleta, não é release.

## Limites do repositório
Alterações deste trabalho ficam restritas a `galeria-ia/`. Os ficheiros e workflows existentes do app de teste não foram modificados.
