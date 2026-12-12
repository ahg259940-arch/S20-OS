# Publicação do Download Center

## GitHub Release do APK

O botão do site usa o endereço estável:

`https://github.com/ahg259940-arch/S20-OS/releases/latest/download/s20-os.apk`

Para esse endereço funcionar, a Release marcada como mais recente precisa conter o asset `s20-os.apk`. O workflow `.github/workflows/release-apk.yml` compila o APK de debug e publica o asset com esse nome. A compilação acontece dentro do workflow; não é necessário baixar um artefato do Actions e anexá-lo manualmente.

Para iniciar uma publicação quando ela estiver autorizada:

1. Confirme que o tag da versão já existe no repositório e representa o código que deve ser distribuído.
2. No GitHub, abra **Actions** → **Publish Android APK release** → **Run workflow**.
3. Informe o tag existente e o nome da Release, confira os dados e execute.
4. Aguarde o workflow concluir. Abra **Releases** e confirme que o asset `s20-os.apk` aparece na Release.
5. Teste o link de download do site.

O workflow agora encerra sem publicar caso já exista uma Release para o tag informado. Ele não cria tags; o checkout falha se o tag escolhido não existir. A publicação ainda é manual e requer permissão `contents: write` nas configurações de Actions do repositório.

## GitHub Pages

O site é estático e está na raiz do repositório (`index.html` e `styles.css`), então não precisa de build.

1. No GitHub, abra **Settings** → **Pages**.
2. Em **Build and deployment**, escolha **Deploy from a branch**.
3. Selecione a branch `main` e a pasta `/(root)`, depois clique em **Save**.
4. Aguarde o deploy mostrado em **Actions** ou na própria tela de Pages. O GitHub exibirá o endereço publicado, normalmente `https://ahg259940-arch.github.io/S20-OS/`.
5. Abra esse endereço e verifique o botão; ele baixa diretamente o asset da Release mais recente.

O deploy do Pages publica os arquivos da branch selecionada. Alterações no site só aparecem depois de enviadas à branch `main`.
