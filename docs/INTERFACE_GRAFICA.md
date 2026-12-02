# Interface Gráfica (Swing)

Protótipo da interface projetada nos croquis (`front/Tela_1..4`), implementado em **Java Swing** com o tema [FlatLaf](https://www.formdev.com/flatlaf/) (único jar extra, só para o visual).

## Como executar

Com JDK 25 ou superior e Maven, gere o JAR executável com todas as dependências:

```bash
mvn package
java -jar target/ttm-0.1.0-SNAPSHOT.jar
```

O JAR pode ser copiado para outra máquina com Java 25 ou superior, sem Maven. Também pode ser aberto com dois cliques se o sistema associar arquivos `.jar` ao Java.

Ou pela IDE: rodar `com.player.App`. As músicas ficam salvas na pasta `musics/` do diretório de execução, que está no `.gitignore`.

## Telas

| Croqui | Implementação | Comportamento |
|--------|---------------|---------------|
| Tela 1 | `StartPanel` | "Digitar Texto" pede o nome e cria uma música vazia. "Fazer Upload" importa um `.txt` com o nome do arquivo. |
| Tela 2 | `EditorPanel` | Editor com rolagem e botão **salvar**; arquivos importados também sobrescrevem o TXT de origem. |
| Tela 3 | `MusicListPanel` | Clique com o botão direito seleciona o item e abre **renomear**, **deletar** (com confirmação) e **exportar música**; área vazia não abre menu. |
| Tela 4 | `EditorPanel` + `PlaybackBar` | Durante a reprodução, o caractere tocado em **cada linha (voz)** fica destacado em vermelho; o editor fica somente-leitura. Comandos sem som (`?`, `!`, espaço...) não ganham destaque; uma voz que já terminou fica sem destaque. |
| Painel à direita | `VoicesPanel` | Um bloco por linha não vazia, com instrumento General MIDI (128 opções), volume, oitava e status. Rolagem vertical quando necessário. |
| Barra inferior | `PlaybackBar` | Progresso (arrastável), Oitava −/+, voltar ao início, play/pause, stop, próxima música, BPM −/+ e volume. |

### Configuração e acompanhamento das vozes

Cada linha não vazia do texto corresponde ao bloco com o mesmo número. Linhas vazias, linhas contendo apenas espaços ou tabulações e a linha vazia após uma quebra final não aparecem no painel. Os padrões se repetem em ciclos: Soprano (instrumento 6, volume 100, oitava 6), Alto (19, 80, 5), Tenor (0, 60, 4) e Baixo (70, 40, 3). Os índices e perfis continuam seguindo as posições das linhas no texto, inclusive as vazias, para preservar a associação com a interpretação e as configurações existentes.

Com a música **parada**, os controles do painel definem os valores iniciais: instrumento 0–127, volume 0–127 e oitava 0–9. A barra inferior mantém um único BPM global (20–300), volume geral (0–127) e deslocamento global de oitava (−6 a +3). O volume da voz é a intensidade das notas; o volume geral continua aplicado separadamente como volume de canal MIDI. A transposição soma o deslocamento à oitava configurada por voz e limita o resultado a 0–9.

Durante reprodução e pausa, o editor e todos os controles de configuração ficam bloqueados. O painel exibe os valores efetivos, incluindo transposição e comandos do texto, no ponto corrente da timeline; o BPM também acompanha seus comandos globais. Busca para frente, busca para trás e retorno ao início reconstruem esses valores a partir dos eventos, sem reinterpretar o texto.

Os estados são **Parada**, **Aguardando entrada** (prefixo de atraso ainda não terminou), **Em execução**, **Pausada** e **Finalizada**. Na pausa, vozes que ainda aguardam entrada ou já terminaram conservam esses estados. Uma voz pode finalizar enquanto as demais continuam. Ao terminar toda a música, os controles voltam aos valores iniciais e são habilitados, mantendo o status Finalizada; parar explicitamente restaura o status Parada.

As configurações iniciais e globais ficam em memória, por identificador da música, ao alternar músicas, renomear, tocar ou exportar. Cada interpretação usa cópias próprias, de modo que comandos não alteram essas configurações. Reprodução e exportação MIDI usam os mesmos valores; exportar outra música durante a pausa não afeta a sessão ativa. As configurações são associadas à posição da linha: inserir ou remover linhas muda a correspondência nessa posição, e configurações de posições removidas ficam disponíveis se forem recriadas. Salvar grava apenas o texto; fechar o aplicativo descarta as configurações da sessão.

## Croquis e justificativas

### Tela 1 — Início

![Tela 1](../front/Tela_1.png)

Oferece os dois modos de entrada exigidos: digitação e importação de TXT. A biblioteca permanece visível para situar a criação no conjunto de músicas salvas.

### Tela 2 — Editor

![Tela 2](../front/Tela_2.jpeg)

O editor ocupa a área principal para favorecer revisão do texto. Salvar mantém músicas criadas localmente e atualiza também a origem de músicas importadas.

### Tela 3 — Ações da biblioteca

![Tela 3](../front/Tela_3.jpeg)

O menu contextual atua somente no item selecionado, reduzindo o risco de renomear, deletar ou exportar a música errada.

### Tela 4 — Reprodução

![Tela 4](../front/Tela_4.png)

O editor é bloqueado durante reprodução e o destaque vermelho acompanha cada voz; a barra reúne progresso, pausa, parada, navegação e parâmetros globais.

## Arquitetura (Clean Architecture)

As dependências apontam só para dentro: a tela conhece o presenter, o presenter conhece os casos de uso, e os casos de uso conhecem o domínio. O domínio não sabe que existe Swing.

```text
 Frameworks / UI        ui.swing.*  (MainWindow, StartPanel, EditorPanel, PlaybackBar, MusicListPanel, VoicesPanel)
        │               FileMusicRepository, JFuguePlayer
        ▼
 Adaptadores            ui.MainPresenter  ◄──  ui.MainView (interface)
        │
        ▼
 Casos de uso           usecase.MusicLibrary, Player
        │
        ▼
 Entidades / domínio    Music, PlayerConfig, Interpreter, DomainMapper, Command
```

O presenter rejeita texto nulo, vazio ou contendo apenas espaços antes de tocar ou exportar.

- **Reuso:** nenhuma regra foi reescrita. Tocar, pausar e exportar usam o `Player`, e a persistência usa o `MusicRepository`.
- A camada `ui.swing` não tem lógica. Por isso ela é a única excluída do gate de cobertura do JaCoCo (`pom.xml`), e o comportamento é testado em `MainPresenterTest` com uma view falsa. `VoicesPanelTest` também verifica renderização, catálogo, rolagem e habilitação dos controles na thread de eventos Swing, sem abrir janela (Surefire com `java.awt.headless=true`).

## Padrões de projeto usados

| Padrão | Onde | Para quê |
|--------|------|----------|
| **MVP (Passive View)** | `MainView` + `MainPresenter` + `MainWindow` | A tela só desenha e repassa eventos. O estado e as decisões ficam no presenter, que pode ser testado sem abrir janela. |
| **Facade** | `MusicLibrary` | Um ponto único para os casos de uso da lista (criar, importar, salvar, renomear, deletar e listar). |
| **Observer** | listeners Swing e `javax.swing.Timer` → `presenter.onTick()` | A tela avisa o presenter dos eventos. O timer consulta o progresso a cada 100 ms. |
| **Adapter** | `JFuguePlayer` (já existia) | Isola o JFugue atrás de `AudioEngine`, que ganhou as consultas de progresso. |
| **Command** | `Command` do interpretador (já existia) | Não foi alterado. |

## Mudanças no backend

A interface precisou de alguns ajustes no backend: persistir o nome, aplicar as configurações ao tocar e exportar, consultar o progresso, a `Timeline` do destaque e a correção do `JFuguePlayer`. Eles estão documentados junto de cada classe em [ARQUITETURA.md](ARQUITETURA.md) e nas mudanças 1 e 2 de [FASE2_IMPLEMENTACAO.md](FASE2_IMPLEMENTACAO.md).

## Suposições e limitações

- "Próxima" (`▶|`) abre a próxima música da lista. "Anterior" (`|◀`) volta ao início da música atual.
- Trocar de música descarta edições não salvas.
- A exportação acrescenta `.mid` ao nome sem extensão e pede confirmação antes de substituir um arquivo existente.
- O áudio depende de dispositivo MIDI disponível na máquina que executa a aplicação.
