package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.ScreenUI;

/** Ajuda disponível antes e durante a carreira. */
public final class GameHelpDialog {
    private GameHelpDialog() { }

    public static void show(Main game, Stage stage) {
        Dialog dialog = new GameDialog("COMO JOGAR • WFL", game.skin);
        dialog.setName("game-help-dialog");
        dialog.setModal(true);
        dialog.setMovable(false);
        Table content = new Table();
        content.top().pad(18);
        section(game, content, "1. ASSUMA SEU CLUBE", "Escolha uma franquia e acompanhe os objetivos em Diretoria e metas. Tudo fica no menu lateral, separado em Clube, Time, Mercado e Liga; recolha-o para ganhar espaço e use os ícones.");
        section(game, content, "2. PREPARE A PARTIDA", "Escolha formação, titulares e banco. A condição física, a moral e a adequação à posição influenciam o rendimento. Atletas lesionados ou suspensos ficam indisponíveis.");
        section(game, content, "3. AVANCE O CALENDÁRIO", "O botão Continuar fica no menu lateral de todas as telas: ele avança os dias, recupera o elenco e para no próximo acontecimento. Na data do jogo, revise o pré-jogo e acompanhe a partida. Nos playoffs, empates são decididos nos pênaltis.");
        section(game, content, "4. COMANDE DURANTE O JOGO", "Pause para ajustar táticas e substituições. O modo AUTO acelera os momentos tranquilos e destaca lances importantes. Simular restante conclui a partida rapidamente.");
        section(game, content, "5. CONSTRUA O FUTURO", "Mantenha sempre alguém em observação na Prospecção do Draft: o jogo avisa quando a equipe estiver parada. Escolha focos de desenvolvimento e dê minutos aos jovens. Negocie trocas, agentes livres e renovações dentro do orçamento; jogadores podem recusar renovar.");
        section(game, content, "CUIDE DO VESTIÁRIO", "Converse com os atletas, escolha o capitão e prometa minutos a quem joga pouco. Promessa cumprida anima e ajuda na renovação; promessa quebrada custa mais do que rende. Quem está insatisfeito pede uma conversa pela caixa de entrada.");
        section(game, content, "6. COMPLETE A TEMPORADA", "Dispute a classificação para os playoffs e siga as etapas da offseason: mercado, staff, loteria e draft. Resolva as pendências para começar o próximo ano.");
        section(game, content, "ATALHOS DE TECLADO", "Espaço continua a carreira em qualquer tela e, na partida, pausa ou continua. Durante o jogo, 1, 2 e 3 escolhem o ritmo (1x, 2.5x e AUTO) e T abre as táticas. Enter confirma o botão principal do pré-jogo, do intervalo e dos resumos. Esc fecha as janelas de menu.");
        section(game, content, "SALVAMENTO E CONTINUIDADE", "Use Salvar no menu lateral e escolha um dos seis slots. Ao concluir sua partida, o jogo salva automaticamente no slot associado àquela carreira. Carregar partida permite escolher outra carreira; Continuar carreira retoma a sessão atual. Cada slot mantém sua própria cópia de segurança.");
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        dialog.getContentTable().add(scroll).width(820).height(640).pad(12);
        TextButton rules = ScreenUI.createPrimaryButton(game.skin, "REGRAS COMPLETAS DA WFL");
        rules.setName("help-rules-button");
        rules.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                LeagueRulesDialog.show(stage, game);
            }
        });
        dialog.getButtonTable().add(rules).width(300f).height(48f).padRight(12f);
        dialog.button("ENTENDI");
        dialog.key(Input.Keys.ESCAPE, true);
        dialog.show(stage);
    }

    private static void section(Main game, Table content, String title, String text) {
        content.add(ScreenUI.createSectionTitle(game.skin, title)).growX().left().padBottom(7).row();
        Label body = ScreenUI.createSubtitle(game.skin, text);
        body.setWrap(true);
        body.setFontScale(ScreenUI.TEXT_HEADING);
        content.add(body).growX().padBottom(22).row();
    }
}
