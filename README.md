# ShortStop Free

Bloqueador de vídeos curtos para Android. Gratuito, sem anúncios, sem conta e **sem permissão de internet**.

> Situação desta versão: o código ainda **não foi compilado nem testado em aparelho**. Só a lógica pura
> (horários, estatísticas, regras de detecção) foi testada.

## 1. Gerar o APK

**Pelo GitHub (não precisa instalar nada; use um computador):**
1. Crie um repositório em github.com.
2. Extraia o zip e envie **o conteúdo** da pasta ShortStopFree (inclusive `.github`) para a raiz do repositório.
3. Abra a aba **Actions**, espere "Gerar APK" ficar verde e baixe **ShortStopFree-APK**.
4. Se ficar vermelho, copie o trecho do erro e envie para correção.

**Pelo Android Studio:** abra a pasta, espere sincronizar e use Build > Build APK(s).

Cada máquina assina com uma chave de teste diferente; para atualizar um APK feito pelo GitHub, desinstale o anterior.

## 2. Instalar no Galaxy S21 FE (Brasil)

Desde 30/09/2026 o Android no Brasil exige que apps tenham desenvolvedor verificado. Escolha um caminho:
- **Por cabo (ADB):** `adb install app-debug.apk` com Depuração USB ligada.
- **Fluxo avançado:** ative o modo desenvolvedor, siga o fluxo para apps não verificados (reiniciar e esperar 1 dia, só na primeira vez) e instale.
- **Conta gratuita de distribuição limitada** no Android Developer Console (até 20 aparelhos): registre o pacote
  `br.com.shortstopfree` e a chave que assina o APK (use uma chave sua, fixa).

Se o Samsung bloquear a instalação: Configurações > Segurança e privacidade > Bloqueador automático
(desligue para instalar e religue depois).

## 3. Ativar
1. Abra o app > **Conceder permissão** > Aplicativos instalados > ShortStop Free > ligar.
2. Se aparecer "Configuração restrita": Configurações > Apps > ShortStop Free > menu ⋮ > **Permitir configurações restritas**.
3. Em Bateria, escolha **Sem restrições**.

## Teste no aparelho
| Teste | Esperado |
|---|---|
| Feed normal do Instagram e do YouTube | sem bloqueio |
| Aba Reels / um Short | tela de bloqueio |
| Reel aberto por mensagem direta | bloqueio |
| TikTok, Kwai | bloqueio ao abrir |
| Botões Voltar e Sair do app | saem do vídeo |
| Pausa de 5 min e horário fora do intervalo | sem bloqueio |

## Arquitetura
- `core/`: regras sem dependência do Android (com testes).
- `data/`: DataStore local.
- `service/`: AccessibilityService e tela de bloqueio.
- `ui/`: Jetpack Compose (Início, Ajustes, Estatísticas).

## Limitações
- A detecção depende dos nomes internos de cada app; uma atualização pode quebrá-la. Use o Diagnóstico em Ajustes.
- Facebook é o menos confiável (heurística pelo rótulo "Reels"). Facebook Lite não é coberto.
- TikTok e Kwai são bloqueados inteiros, incluindo mensagens.
- Vídeos curtos em navegadores não são bloqueados.
- O usuário sempre pode desligar o serviço ou desinstalar o app; isso é uma regra do Android.
- Google Play: apps deste tipo precisam da declaração de uso de Acessibilidade, aviso em destaque (já incluído)
  e política de privacidade; a publicação depende de análise do Google.
