# Teclado acessível — pasta de projeto autónoma

Este projeto é uma base **não compilada e não testada em dispositivo**. O nome exibido está provisoriamente definido como `RoyalKeys` em `project/project.properties` e pode ser alterado em `APP_NAME`; o identificador de pacote também está configurável em `APPLICATION_ID`.

O projeto Android completo está arquivado em `teclado-acessivel-project.zip` para manter a pasta autónoma no repositório com uma alteração mínima e um workflow dedicado. O workflow `Compilar teclado acessível (isolado)` extrai apenas este arquivo e tenta `assembleDebug`; não chama nem altera os projetos/workflows da Galeria ou o app de teste. Para compilar localmente, extrai o ZIP, usa JDK 8, Android SDK Platform 28, Build Tools 28.0.3 e NDK 16.1.4479499 e executa `./gradlew assembleDebug` na raiz extraída.

## Verificações estáticas e avisos

- A fonte `main.lua` dentro do ZIP é byte a byte a fornecida em `Teclado_Acessivel_Lua_Principal_Final.txt`.
- O Manifest declara `InputMethodService`, permissão `BIND_INPUT_METHOD`, intent `android.view.InputMethod` e metadata `@xml/method`; as classes Java referenciadas foram alinhadas ao pacote configurado.
- O runtime recebe `main.lua` no diretório privado esperado pelo LuaService; o launcher abre o ficheiro através de `LuaActivity`.
- A base usa AGP 3.1.4, Gradle 4.6, SDK/target 28, minSdk 23 e apenas `armeabi-v7a` (32-bit), com NDK e diversas bibliotecas nativas antigas. Isso não garante compatibilidade com todos os dispositivos Android 12 ou atuais.
- O workflow remoto ainda precisa provar se esse toolchain compila. Um build bem-sucedido apenas comprova geração do APK, não que o IME funciona em telefone. Não inclua chaves de API reais na fonte: configure-as no ecrã da aplicação depois da instalação.
