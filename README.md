# VTuber Mobile

Três amigos, cada um no próprio celular, aparecem juntos numa live como VTubers. A boca de cada boneco segue a voz de cada pessoa.

- **App Android:** [baixar a versão mais nova](https://github.com/ikaroqbtigov2-collab/Vtuber-mobile/releases/latest)
- **Site:** https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/

## O que faz

- Sala por código, com voz direta entre os celulares
- Bonecos prontos (Rubi, Bruma, Tosta e Cogu) ou o seu: imagens, PSD em camadas, GLB ou VRM
- Modo TikTok (transmite a tela) e PRISM Live (link com fundo transparente)
- Bolinha flutuante com expressões e sala que continua em segundo plano no Android
- Conta opcional por e-mail

## Ligar as contas

1. Crie um projeto em https://console.firebase.google.com e adicione um app da Web.
2. Em Authentication, ative **E-mail/senha**.
3. Em Firestore Database, crie o banco e cole as regras de `servidor/firestore.rules`.
4. Coloque `apiKey` e `projectId` em `servidor/conta.json` e monte o site de novo.

## Assinatura do app

Para as versões novas instalarem por cima das antigas, crie os segredos `CHAVE_B64` e `CHAVE_SENHA` em Settings > Secrets and variables > Actions.

Bibliotecas: three.js, three-vrm, PeerJS e ag-psd (MIT).
