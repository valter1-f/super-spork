# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência tem 7.159 linhas e é usada como inventário funcional. O app usa Java e widgets Android nativos; não inclui nem executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído até 90fb4bd
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico e Definições.
- Seletor de imagens múltiplas (máx. quatro), entrada SEND/SEND_MULTIPLE, pré-visualização e remoção.
- Captura básica via app de câmara externa, não o fluxo guiado nativo da referência.
- Chave Mistral cifrada com Android Keystore e migração da chave antiga; carregamento de modelos da conta, escolha manual e requests de chat/análise. A seleção da lista não filtra capacidades de visão sem dados explícitos.
- Histórico local com pesquisa, filtro/favoritos, eliminação individual e exportação CSV/TXT; o resultado mais recente também permanece visível ao mudar de ecrã.
- Catálogo de dez idiomas para idioma de resposta; não equivale à localização integral da interface.
- Modos selecionáveis e guardados: geral, OCR, documento, pessoa, produto/rótulo, cores e comparação. Cada modo acrescenta instruções ao prompt e mantém o idioma de resposta escolhido. Comparação exige pelo menos duas imagens. OCR/documento pedem transcrição fiel e marcam incerteza; documento não implementa multipasso. Modo pessoa limita a descrição a características visuais não sensíveis e proíbe identificação/inferências sensíveis.
- Compilação do workflow “Compilar Galeria Android nativa” passou para 90fb4bd (run 52007504895, 26-12-2026). O build não comprova execução, qualidade das respostas nem acessibilidade em dispositivo.

## Lacunas de paridade (a implementar/verificar)
- A lista Mistral não é filtrada por suporte a visão; os dados/capacidades necessários não foram confirmados. Sem seleção automática, limite diário, cache ou retry.
- Documento multipasso, captura de texto, tamanho configurável da descrição, preparação/rotação/recorte/zoom, análise de nitidez, cancelamento, progresso e streaming.
- Câmara nativa guiada: detecção de face/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmera, vibração, salvamento e ciclo de atividade.
- Partilhar a imagem real junto à descrição; atualmente a partilha é só de texto.
- Sessões de chat, lista/renomeação/exclusão/limpeza, rascunhos, anexos de imagens, contexto visual, cópia/eliminação de mensagens e exportação.
- Localização completa em dez idiomas e RTL; atualmente a interface permanece principalmente em português. Fala/ditado, consentimento/velocidade TTS e traduções também não foram migrados.
- Definições completas: tema claro/escuro/alto contraste, tamanho da fonte, idioma de interface/voz, vibração, cache, modelo automático, preferências de estrutura/qualidade e reset preservando dados.
- Consultas rápidas, hora, tradução, guardar/exportar descrição com imagem e demais fluxos de erro e preferências da referência.
- Nenhum teste em dispositivo, auditoria TalkBack ou revisão funcional linha a linha de toda a referência foi feito. Não marcar como paridade completa nem release.

## Limites do repositório
Alterações deste trabalho ficam restritas a `galeria-ia/`. Os ficheiros e workflows existentes do app de teste não foram modificados.
