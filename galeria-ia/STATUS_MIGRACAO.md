# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e foi usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui/executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico, Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral cifrada em preferências locais com AES-GCM e chave de cifragem Android Keystore. Migração da antiga chave em texto tenta gravar ciphertext antes de remover o valor legado; em caso de falha, mantém o valor legado disponível para migração/reentrada e não o apaga silenciosamente. Não inclua chaves pessoais num APK distribuído.
- Carregamento de modelos, análise de imagem e chat usam a chave através de getApiKey().
- Histórico local com pesquisa por descrição/modelo, filtro de favoritos, favoritos, eliminação individual e exportação CSV/TXT pelo menu de partilha de texto.
- Controlos nativos e avisos de estado básicos; sem auditoria real de TalkBack/dispositivo.

## Build — 26 de dezembro de 2026
O commit 75fe186 (adicionar proteção Android Keystore) falhou no workflow Galeria nativa, execução 52005983522: javac reportou em MainActivity.java:113 que `key` não era final/efetivamente final dentro da lambda de fetchModels(). O APK workflow distinto do mesmo commit passou (52005983556), mas não é verificação da Galeria. O erro foi corrigido em MainActivity.java capturando a chave efetiva numa variável final; a correção também evita remover a chave legada quando a cifragem/gravação falha. O resultado do workflow Galeria disparado pela correção ainda deve ser confirmado no Actions antes de marcar a compilação como aprovada.

## Lacunas de paridade (a implementar)
- Modos/prompt especializados geral, OCR, documento, pessoa, produto/rótulo, cores e comparação; documentos multipasso, captura de texto e comprimento da descrição.
- Câmera nativa guiada: detecção de face/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera, vibração, salvamento e ciclo de atividade.
- Transformações/rotação/recorte, zoom/prévia, qualidade/preparação, nitidez, recaptura; cancelamento, progresso/streaming, retry, cache, filtro de modelos com visão, seleção automática e uso diário.
- Compartilhar a imagem real junto à descrição; no momento só há partilha de texto.
- Sessões de chat, lista/renomeação/exclusão/limpeza, rascunhos, anexos de imagens, cópia/exclusão de mensagens, contexto visual e exportação.
- Localização completa em dez idiomas e RTL; atualmente o seletor só ajusta a preferência/prompt da resposta. Fala/ditado, consentimento/velocidade TTS e traduções também não foram migrados.
- Definições completas: tema claro/escuro/alto contraste, tamanho da fonte, idiomas da UI/voz, vibração, cache, modelo automático, modos de documento/estrutura/qualidade, reset preservando dados e demais preferências.
- Demais ações: consultas rápidas, hora, tradução, salvar/exportar descrição, múltiplas preferências e fluxos de erro/retry da referência.

## Verificação
Builds no GitHub Actions são evidência apenas da compilação indicada, não de execução, API ou acessibilidade em dispositivo. O workflow do app de teste não é evidência para a Galeria. Migração incompleta: nenhuma alegação de paridade ou conclusão.
