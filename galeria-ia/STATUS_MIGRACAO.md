# Galeria com IA — estado da migração Java nativa

Revisão de 27/12/2026: a referência inclui idioma da interface e da voz, fonte, vibração, leitura, temas, câmara e OCR nas Definições; recorte, câmara guiada, tradução, leitura e exportações na Galeria. A maioria ainda falta. Crédito do desenvolvedor, cópia da descrição e validação do modelo antes de enviar compilados no build 52077537797 (703e057), sem teste no dispositivo. A migração continua incompleta: a referência funcional tem 7.159 linhas. O app final está a ser refeito em Java com widgets Android nativos; não inclui nem executa Lua. Mantém Galeria, Assistente, Histórico e Definições, sem esconder a navegação de sistema. O app de teste e os seus workflows são separados e não foram modificados.

## Implementado e compilado
- Guardar Foto: opção persistente, desligada por padrão. Na captura delegada, sem guardar usa área privada temporária; com guardar tenta publicar no MediaStore, e até Android 9 recorre à miniatura devolvida. A aplicação externa de câmara pode guardar cópias por conta própria. Build 52138399953 (commit cfc3438) compilou; não houve teste de captura, cancelamento, recriação, partilha ou TalkBack no telemóvel. Modo de captura guiada automática/manual não foi implementado.
- Definições (build 52137563751, commit 4876740): tamanho do texto (quatro opções), vibração ao concluir análise ou resposta e extensão da descrição persistentes. O enquadramento ainda não vibra: a câmara guiada não existe. O tamanho cobre os textos da interface carregados na renderização; listas e diálogos Android e conteúdos criados depois precisam de revisão. A extensão é instrução ao modelo, sem garantia de comprimento. Não testado em dispositivo ou com TalkBack.
- Galeria: seleção de até quatro imagens, pré-visualização, faixa de miniaturas selecionáveis, remoção individual, zoom e rotação apenas visuais. A URI original continua a ser usada para análise e partilha.
- Entrada por intents SEND e SEND_MULTIPLE: lê EXTRA_STREAM e ClipData, remove URIs duplicadas e limita a quatro imagens. Ainda precisa ser testada com apps de origem no telemóvel.
- Captura básica via app de câmara externa, com tentativa de saída MediaStore em alta resolução e fallback de miniatura; não é a câmara guiada da referência e não foi testada em dispositivo.
- Mistral: chave cifrada por Android Keystore, seleção manual de modelos e pedidos de análise/chat. Modos geral, OCR, documento, pessoa, produto/rótulo, cores e comparação; os prompts detalhados são usados, comparação requer duas imagens. A lista de modelos ainda não filtra capacidade de visão.
- Assistente: sessões locais podem ser criadas, abertas, renomeadas e apagadas. O título ativo aparece na conversa; a primeira mensagem dá nome à sessão enquanto ela tiver o nome padrão. Até 20 mensagens recentes são enviadas à Mistral por pedido; mensagens antigas não são apagadas do armazenamento local. A tela informa que mensagem e contexto recente são enviados ao serviço.
- Ditado Android via ACTION_RECOGNIZE_SPEECH. O texto reconhecido entra no campo editável, sem envio automático; depende do serviço de reconhecimento instalado.
- Mensagens do chat podem ser copiadas ou apagadas com confirmação. A opção de apagar todas as conversas pede confirmação, inclui o texto não enviado, preserva o histórico de análises e bloqueia a limpeza enquanto houver pedido em curso; ainda precisa de teste no telemóvel. A lista de sessões mostra data de criação, última atividade e prévia da última mensagem. A atividade é registada ao enviar mensagem e receber resposta; nas conversas antigas sem registo, aparece como indisponível até nova atividade. O pedido usa o contexto e a sessão de origem; se a sessão for apagada antes da resposta, esta não é guardada. Enviar outra mensagem fica bloqueado enquanto há pedido em curso. A troca de conversa, receção, rascunho e datas ainda precisam de teste em dispositivo. A partilha da transcrição completa ainda falta.
- Histórico de análises: pesquisa, favoritos, copiar, renomear, apagar individualmente, limpar e partilhar exportações CSV/TXT. CSV pode ser partilhado como texto ou guardado num ficheiro pelo seletor Android; o salvamento ainda não foi testado em dispositivo.
- Definições incluem chave Mistral, modelos, idioma das respostas (dez opções) e opção persistente de alto contraste para os ecrãs do app; não é localização integral da interface. A aparência dos diálogos do Android não foi alterada. Alto contraste e seleção de idioma/modo precisam de testes no telemóvel e com TalkBack.

## Builds dedicados aprovados — 27/12/2026: preferência persistente de idioma de voz, ditado na Galeria e Assistente encaminhado ao rascunho correto sem envio automático. Build dedicado 52079026713 aprovado (assembleDebug); testes reais e TalkBack pendentes. — 27/12/2026: preferência persistente de idioma de voz, ditado na Galeria e Assistente encaminhado ao rascunho correto sem envio automático. Build dedicado 52079026713 aprovado (assembleDebug); testes reais e TalkBack pendentes. — 27/12/2026: preferência persistente de idioma de voz, ditado na Galeria e Assistente encaminhado ao rascunho correto sem envio automático. Build dedicado 52079026713 aprovado (assembleDebug); testes reais e TalkBack pendentes.
- `52018482713` — título ativo, ditado, prompts de modo, limite de comparação e intents de imagem (`c0c1adf`).
- `52019308059` — contexto de chat até 20 mensagens e aviso de envio à Mistral (`dae445a`).
- `52019825607` — título novo baseado na primeira mensagem (`d24a10f`).
- `52020159346` — copiar e apagar mensagens individuais (`648fc7b`); `52073121610` — data de criação e prévia das conversas (`8532471`); `52073534838` — opção de guardar CSV (`516936e`); `52074430873` — apagar todas as conversas (`64966de`); `52075935998` — opção de alto contraste (`86dd7d5`); `52076835920` — última atividade e associação da resposta à sessão de origem (`0cc973d`).

Os workflows confirmam compilação assembleDebug, não uso real ou paridade.

## Lacunas de paridade
- Câmara guiada nativa: deteção de rosto/documento, alinhamento, instruções, captura automática/manual, flash, troca de câmara, vibração e salvamento.
- OCR/documentos avançados: multipasso, pré-processamento, avaliação de nitidez, opções configuráveis, recorte e transformações aplicadas à imagem enviada.
- Assistente: anexos/contexto visual, validação da última atividade, áudio real, TTS/consentimento/velocidade e exportação completa.
- Definições: localização integral e RTL, outros temas e revisão integral do alto contraste, cobertura completa do tamanho da fonte, localização integral e RTL, vibração de enquadramento, cache, modelo automático, limites e reposição seletiva.
- Filtragem de modelos compatíveis com visão, cache, cancelamento, progresso, streaming e retry/backoff.
- Testes reais de gravação CSV, partilha, câmara e ditado no telemóvel; verificar também o desempenho da exportação em históricos extensos.
- Sem auditoria TalkBack ou revisão funcional integral linha a linha. Não declarar paridade completa nem release.

## Limites
- Os workflows dedicados comprovam apenas compilação; nenhum teste em dispositivo foi feito.
- Alterações limitadas a `galeria-ia/`; os ficheiros e workflows do app de teste foram preservados.
