# RXIS-SENSI-V3

Projeto Android do RXIS-SENSI-V3. O repositório está preparado para compilar o APK pelo **GitHub Actions**, sem precisar instalar Android Studio no computador.

## Como gerar o APK pelo GitHub

1. Entre no GitHub e crie um repositório novo chamado `RXIS-SENSI-V3`.
2. Envie todos os arquivos e pastas deste projeto para a raiz do repositório (não envie o arquivo ZIP dentro do repositório).
3. Abra a aba **Actions** do repositório.
4. Se aparecer a opção, clique em **I understand my workflows, go ahead and enable them**.
5. O fluxo **Gerar APK** começa automaticamente quando você envia os arquivos. Também é possível abrir o fluxo, clicar em **Run workflow** e confirmar.
6. Quando terminar com sucesso, abra a execução concluída, desça até **Artifacts** e baixe `RXIS-SENSI-V3-APK`.
7. Extraia o ZIP baixado para encontrar `app-debug.apk`.

## O que está configurado

- Nome do aplicativo: RXIS-SENSI-V3
- Versão Android: 3.0 (versionCode 3)
- Compilação automática com GitHub Actions
- APK de depuração disponibilizado como artefato

## Importante

- O APK gerado é uma versão **debug**, adequada para testes. Não é uma versão de lançamento assinada para publicação na Play Store.
- Não coloque senhas, arquivos `.jks` ou `.keystore` no repositório. Este projeto não depende de uma chave privada embutida.
- A aba Precision Legit oferece calibração manual de sensibilidade; não controla mira nem recuo dentro do jogo. O Estabilizador aplica apenas ajustes de sistema Android suportados pelo aparelho e pelas permissões concedidas.
- Alguns ajustes podem não estar disponíveis em todos os celulares.
