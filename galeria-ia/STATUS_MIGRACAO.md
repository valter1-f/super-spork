# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e foi usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui/executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído até b73d0ec
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico, Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral em preferências locais, carregamento de modelos, análise de imagem e chat. A chave não está embutida no APK, mas não é cifrada.
- Histórico local com pesquisa por descrição/modelo, filtro de favoritos, favoritos, eliminação individual e exportação CSV/TXT pelo menu de partilha de texto.
- Controlos nativos e avisos de estado básicos; sem auditoria real de TalkBack/dispositivo.

A alteração recente adicionou helpers de busca/exportação em HistoryRepository.java e os controles em MainActivity.java, um arquivo por commit. O app de teste e seus workflows não foram alterados.

## Lacunas de paridade (a implementar)
- Modos/prompt especializados geral, OCR, documento, pessoa, produto/rótulo, cores e comparação; documentos multipasso, captura de texto e comprimento da descrição.
- Câmera nativa guiada: detecção de face/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera, vibração, salvamento e ciclo de atividade.
- Transformações/rotação/recorte, zoom/prévia, qualidade/preparação, nitidez, recaptura; cancelamento, progresso/streaming, retry, cache, filtro de modelos com visão, seleção automática e uso diário.
- Compartilhar a imagem real junto à descrição; no momento só há partilha de texto.
- Sessões de chat, lista/renomeação/exclusão/limpeza, rascunhos, anexos de imagens, cópia/exclusão de mensagens, contexto visual e exportação.
- Localização completa em dez idiomas e RTL; atualmente o seletor só ajusta a preferência/prompt da resposta. Fala/ditado, consentimento/velocidade TTS e traduções também não foram migrados.
- Definições completas: tema claro/escuro/alto contraste, tamanho da fonte, idiomas da UI/voz, vibração, cache, modelo automático, modos de documento/estrutura/qualidade, reset preservando dados e gestão segura de chave.
- Demais ações: consultas rápidas, hora, tradução, salvar/exportar descrição, múltiplas preferências e fluxos de erro/retry da referência.

## Verificação
Workflow Galeria nativa para commit 22d4b39 passou. Workflow do commit b73d0ec está a validar os dois commits de histórico; só marcar builds depois de conclusão bem-sucedida. Build não prova execução/API nem acessibilidade em dispositivo. O workflow do app de teste não é evidência para a Galeria. Escopo de alterações: apenas `galeria-ia/`.
