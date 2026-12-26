package mz.dr.mario.galeriaia;

/** Analysis modes used to guide image prompts; this helper contains no Android UI state. */
public final class AnalysisMode {
  private AnalysisMode() {}

  public static final String GENERAL = "Geral";
  public static final String OCR = "Ler texto (OCR)";
  public static final String DOCUMENT = "Documento";
  public static final String PERSON = "Pessoa";
  public static final String PRODUCT = "Produto / rótulo";
  public static final String COLORS = "Cores";
  public static final String COMPARISON = "Comparação";

  public static final String[] OPTIONS = { GENERAL, OCR, DOCUMENT, PERSON, PRODUCT, COLORS, COMPARISON };

  public static boolean requiresTwoImages(String mode) {
    return COMPARISON.equals(mode);
  }

  /** Builds a mode-specific instruction while explicitly honoring the user's response language. */
  public static String buildPrompt(String mode, String responseLanguage, String question) {
    String instruction;
    if (OCR.equals(mode)) {
      instruction = "Transcreva todo o texto legível da imagem fielmente, preservando linhas, números, pontuação e a ordem de leitura. Marque trechos incertos como [ilegível]; não adivinhe nem resuma. Depois, se útil, indique brevemente o contexto do texto.";
    } else if (DOCUMENT.equals(mode)) {
      instruction = "Analise esta imagem de documento. Transcreva o texto legível na ordem de leitura, mantendo títulos, secções e linhas. Preserve literalmente nomes, datas, números e valores; assinale trechos incertos como [ilegível] e nunca complete conteúdo ausente. Se houver várias imagens, trate-as como páginas pela ordem selecionada, sem afirmar processamento multipasso.";
    } else if (PERSON.equals(mode)) {
      instruction = "Descreva a pessoa apenas por características visuais não sensíveis e observáveis, como roupa, pose e posição na cena. Não identifique nem tente inferir identidade, nome, idade exata, etnia, saúde, personalidade ou outros atributos sensíveis. Se a pessoa não estiver claramente visível, diga isso.";
    } else if (PRODUCT.equals(mode)) {
      instruction = "Descreva o produto e leia apenas os detalhes de rótulo, marca, tipo, quantidade, ingredientes ou instruções que estejam realmente legíveis. Indique incerteza quando o texto não puder ser confirmado; não invente composição, preço ou propriedades.";
    } else if (COLORS.equals(mode)) {
      instruction = "Descreva as cores dominantes e secundárias, onde aparecem e os contrastes visuais. Use nomes de cores comuns e não alegue valores técnicos exatos nem condições de iluminação que não possam ser determinadas.";
    } else if (COMPARISON.equals(mode)) {
      instruction = "Compare as imagens fornecidas, referindo-se a elas como imagem 1, imagem 2 e assim por diante, na ordem recebida. Aponte semelhanças e diferenças visíveis de forma objetiva; não suponha que retratem o mesmo momento, pessoa ou objeto sem evidência.";
    } else {
      instruction = "Descreva o conteúdo visual com precisão, separando observações claras de incertezas. Não invente detalhes nem deduza informações que a imagem não permite confirmar.";
    }
    String lang = responseLanguage == null || responseLanguage.trim().isEmpty() ? "Português" : responseLanguage.trim();
    String user = question == null ? "" : question.trim();
    return instruction + " Responda em " + lang + "." + (user.isEmpty() ? "" : " Pedido adicional do utilizador: " + user);
  }
}
