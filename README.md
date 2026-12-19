# DeX Touch

<img src="docs/icon.png" alt="Ícone do DeX Touch" width="96" />

Aplicativo Kotlin nativo para visualizar e controlar a área de trabalho do Samsung DeX na tela do Galaxy S9+. Use as setas e botões da interface DeX por toque ou abra **Teclado** para digitar diretamente na janela remota.

O S9 precisa estar com o DeX ativo (por exemplo, conectado ao HY300). O botão **DeX** abre o seletor de conexão do sistema. Volte ao DeX Touch e use **Reconectar** se necessário. O vídeo é capturado do display virtual 2 por um servidor scrcpy 3.3.4 e decodificado por MediaCodec; o canal de controle injeta coordenadas, toques e texto nesse display. O Termux inicia o servidor via ADB local autorizado (`127.0.0.1:5555`). Não há transmissão para fora do aparelho.

## Instalação e desenvolvimento no Termux

O aplicativo usa o projeto em `~/Projetos/produtos/dex-touch-kotlin` no Termux para iniciar o servidor local. Ative o ADB local do S9 e a opção `allow-external-apps` do Termux. Tenha Java, Kotlin, Node.js 22 ou superior, ADB, AAPT2, D8 e apksigner disponíveis.

```sh
mkdir -p ~/Projetos/produtos
git clone https://github.com/puppe1990/dex-touch-kotlin ~/Projetos/produtos/dex-touch-kotlin
cd ~/Projetos/produtos/dex-touch-kotlin
npm ci
npm run ci
bash scripts/build-apk.sh
adb -s 127.0.0.1:5555 install -r build/dex-touch.apk
```

Os scripts baixam o Android SDK stub, JUnit, ktlint e o servidor scrcpy 3.3.4 na pasta `.tools/`. O Husky roda Prettier, ktlint e os testes de unidade antes de cada commit. O GitHub Actions executa a mesma verificação e disponibiliza o APK de diagnóstico como artefato da execução.

Servidor scrcpy de código aberto (Apache 2.0): https://github.com/Genymobile/scrcpy/releases/tag/v3.3.4.
