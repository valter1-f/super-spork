# Galeria com IA — estado da migração Java nativa

Migração em andamento, sem paridade completa. A referência de 7.159 linhas serve como inventário funcional. O app usa Java e widgets Android nativos; não inclui nem executa Lua. Não exibe identidade pessoal do criador e mantém a navegação de sistema.

## Incluído
- Activity nativa; quatro separadores: Galeria, Assistente, Histórico e Definições.
- Seleção de até quatro imagens, pré-visualização, faixa de miniaturas com seleção e remoção por imagem, controlos de zoom/rotação apenas visuais, e partilha de imagem com descrição.
- Receção ACTION_SEND/ACTION_SEND_MULTIPLE com ClipData/EXTRA_STREAM, URI únicas e limite de quatro imagens.
- Captura básica via aplicação de câmara externa, não o fluxo guiado da referência.
- Chave Mistral cifrada com Android Keystore; seleção de modelo; análise e conversa; histórico local com pesquisa/favoritos/renomeação/exportação.
- Modos geral, OCR, documento, pessoa, produto/rótulo, cores e comparação. Prompts agora chamam AnalysisMode.buildPrompt; comparação requer no mínimo duas imagens. Documento continua sem multipasso.
- Sessões de chat locais: criar, abrir, renomear e apagar; mensagens até 20 por sessão; partilha de transcrição.
- Assistente exibe o título da sessão atual, inclusive após abrir, criar ou renomear. Ditado Android via ACTION_RECOGNIZE_SPEECH no idioma de resposta selecionado; texto reconhecido é inserido/editável no campo e nunca enviado automaticamente. Não foi adicionada permissão RECORD_AUDIO: o serviço de reconhecimento do sistema controla o microfone; ausência do reconhecedor é tratada com aviso.
- Workflow dedicado “Compilar Galeria Android nativa” passou no run 52018482713 para commit c0c1adf (`assembleDebug`). A build comprova compilação, não execução.

## Lacunas / limites conhecidos
- Sem teste em dispositivo ou auditoria TalkBack; compatibilidade e qualidade do reconhecedor dependem do sistema e serviço de voz instalados.
- A captura de câmara externa não é guiada; saída em resolução completa depende do app de câmara.
- Rotação/zoom são apenas visuais; recorte, transformações persistentes/enviadas, multipasso de documento e preparação de imagem não estão implementados.
- A interface não está totalmente traduzida para os dez idiomas nem suporta RTL; o seletor é do idioma de resposta. Sem TTS migrado, consentimento/velocidade de fala, filtragem por capacidade de visão ou seleção automática de modelo.
- Conversas não guardam anexos de imagem/contexto visual, prévias/data de sessão, limpeza global nem ações de copiar/apagar mensagem.
- Restam definições avançadas, fluxos de câmara guiada, cache/retry/streaming/cancelamento e outros comportamentos da referência. Não afirmar paridade integral nem release.

## Limites do repositório
Alterações deste incremento ficam restritas a `galeria-ia/`; ficheiros e workflows do app de teste não foram modificados. O build dedicado valida apenas compilação, não execução nem acessibilidade em aparelho.
