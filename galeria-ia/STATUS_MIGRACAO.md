# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e é usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui nem executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído até f77d953
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico e Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral cifrada com Android Keystore e migração da chave antiga; carregamento de modelos da conta, escolha manual e requests de chat/análise. A seleção da lista não filtra capacidades de visão sem dados explícitos.
- Histórico local com pesquisa, filtro/favoritos, eliminação individual e exportação CSV/TXT; o resultado mais recente também permanece visível ao mudar de ecrã.
- Catálogo de dez idiomas para idioma de resposta; não equivale à localização integral da interface.
- Modos selecionáveis e guardados: geral, OCR, documento, pessoa, produto/rótulo, cores e comparação. Cada modo acrescenta instruções ao prompt e mantém o idioma de resposta escolhido. Comparação exige pelo menos duas imagens. OCR/documento pedem transcrição fiel e marcam incerteza; documento não implementa multipasso. Modo pessoa limita a descrição a características visuais não sensíveis e proíbe identificação/inferências sensíveis.
- A ação “Partilhar imagem e descrição” envia a URI da imagem selecionada e o texto da descrição juntos por ACTION_SEND, com MIME de imagem e permissão de leitura. Depende do app destinatário suportar texto e anexo de imagem na mesma partilha; a URI mantém acesso dependente da origem.
- Sessões locais de conversa: lista de conversas, abrir/criar, renomear e apagar individualmente; as mensagens são limitadas às 20 mais recentes por sessão. A sessão antiga guardada em `messages` é migrada para uma primeira sessão quando ainda não há sessões guardadas.
- Correção de build em f77d953: o run 52008896775 falhou na compilação Java por `JSONException` não tratada em `renameChatSession` e `saveMessages`. Foram adicionados tratamentos da exceção; a renomeação aborta com aviso se não puder atualizar, e a gravação não substitui os dados persistidos em caso de falha. O workflow dedicado “Compilar Galeria Android nativa” passou no run 52009832076 para o commit f77d953. O workflow separado “Compilar APK” não é evidência deste build da Galeria.
- O workflow dedicado compila um APK de desenvolvimento (rascunho). Build verde comprova compilação, não execução, preservação de dados em dispositivo, integração de partilha em todos os destinatários, qualidade das respostas ou acessibilidade em dispositivo.

## Lacunas de paridade (a implementar/verificar)
- A lista Mistral não é filtrada por suporte a visão; os dados/capacidades necessários não foram confirmados. Sem seleção automática, limite diário, cache ou retry.
- Documento multipasso, captura de texto, tamanho configurável da descrição, preparação/rotação/recorte/zoom, análise de nitidez, cancelamento, progresso e streaming.
- Câmara nativa guiada: detecção de face/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera, vibração, salvamento e ciclo de atividade.
- Sessões de chat ainda não incluem anexos de imagens/contexto visual, prévias/data de sessão, limpeza de todas as sessões, cópia/eliminação de mensagens ou exportação.
- Localização completa em dez idiomas e RTL; atualmente a interface permanece principalmente em português. Fala/ditado, consentimento/velocidade TTS e traduções também não foram migrados.
- Definições completas: tema claro/escuro/alto contraste, tamanho da fonte, idioma de interface/voz, vibração, cache, modelo automático, preferências de estrutura/qualidade e reset preservando dados.
- Consultas rápidas, hora, tradução, guardar/exportar descrição com imagem e demais fluxos de erro e preferências da referência.
- Nenhum teste em dispositivo, auditoria TalkBack ou revisão funcional linha a linha de toda a referência foi feito. Não marcar como paridade completa nem release.

## Limites do repositório
Alterações deste trabalho ficam restritas a `galeria-ia/`. Os ficheiros e workflows existentes do app de teste não foram modificados.
