package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.IncomingTradeOfferService;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Tela de espera das buscas de troca. A conta roda em outra thread e só lê a liga; enquanto isso
 * esta janela cobre os controles e segue animada, então nada muda no meio da busca.
 */
final class TradeSearchDialog extends GameDialog {
    static final String NAME = "trade-search";
    private static final float WIDTH = 760f, CREST = 132f;
    /** Tempo mínimo na tela: abaixo disso a janela só piscaria. */
    private static final float MINIMUM = .9f;
    private static final float CLUB_TIME = .34f, LINE_TIME = 1.1f;
    private static final int CRESTS = 7;

    private static final String[] CALLS = {"Os telefones da diretoria estão tocando...", "Os clubes avaliam o seu elenco...",
        "Conferindo teto salarial e tamanho dos elencos...", "Separando a melhor proposta..."};
    private static final String[] SEARCH = {"Consultando as outras franquias...", "Comparando o que cada clube precisa...",
        "Conferindo teto salarial e tamanho dos elencos...", "Ordenando as trocas que seriam aceitas..."};

    private final List<Texture> textures = new ArrayList<>();
    private final List<Drawable> partners = new ArrayList<>();
    private final Image partner = new Image();
    private final Label line;
    private final String[] lines;
    private final Runnable finish;
    private final Task task;
    private float time;

    private static final class Task extends Thread {
        private volatile boolean done;
        private final Runnable work;

        private Task(Runnable work) {
            super("wfl-trade-search");
            this.work = work;
            setDaemon(true);
        }

        @Override public void run() {
            try {
                work.run();
            } catch (RuntimeException failure) {
                Gdx.app.error("TradeSearch", "A busca de trocas falhou.", failure);
            } finally {
                done = true;
            }
        }
    }

    private TradeSearchDialog(Main game, Club club, String title, String[] lines, Runnable work, Runnable finish) {
        super(title, game.skin);
        this.lines = lines;
        this.finish = finish;
        setName(NAME);
        setModal(true);

        Table body = new Table();
        Table crests = new Table();
        Image own = new Image(crest(club));
        own.setScaling(Scaling.fit);
        partner.setScaling(Scaling.fit);
        List<Club> others = new ArrayList<>(game.league.getClubs());
        others.remove(club);
        Collections.shuffle(others);
        for (Club other : others.subList(0, Math.min(CRESTS, others.size()))) {
            Drawable logo = crest(other);
            if (logo != null) partners.add(logo);
        }
        if (!partners.isEmpty()) partner.setDrawable(partners.get(0));
        crests.add(own).size(CREST);
        crests.add(new Signal()).growX().height(CREST).pad(0f, 22f, 0f, 22f);
        crests.add(partner).size(CREST);
        body.add(crests).growX().padBottom(18f).row();

        line = ScreenUI.createBoldValue(game.skin, lines[0], StyleFactory.TEXT_PRIMARY, Align.center);
        line.setFontScale(ScreenUI.TEXT_VALUE);
        body.add(line).growX().padBottom(14f).row();
        body.add(new Bar()).growX().height(10f);
        getContentTable().add(body).width(WIDTH).pad(18f, 14f, 26f, 14f);

        task = new Task(work);
        task.start();
    }

    /** @param onResult recebe o resultado na thread do jogo; null quando a busca não achou nada */
    static <T> void run(Stage stage, Main game, Club club, String title, boolean incoming, Supplier<T> search, Consumer<T> onResult) {
        if (isRunning(stage)) return;
        List<T> found = Collections.synchronizedList(new ArrayList<>());
        new TradeSearchDialog(game, club, title, incoming ? CALLS : SEARCH, () -> found.add(search.get()),
            () -> onResult.accept(found.isEmpty() ? null : found.get(0))).show(stage);
    }

    static boolean isRunning(Stage stage) { return stage != null && stage.getRoot().findActor(NAME) != null; }

    /**
     * Mostra a proposta pendente ou procura a da semana, com a espera à vista.
     *
     * @param otherwise segue o fluxo quando a busca termina sem proposta
     * @return true se há uma janela aberta; false se não há nada a mostrar e quem chamou deve seguir sozinho
     */
    static boolean receiveOffer(Stage stage, Main game, Club club, Runnable otherwise) {
        if (stage == null) return false;
        if (IncomingTradeOfferDialog.showPending(stage, game, club)) {
            // Uma proposta por vez: a que está na mesa vale pela desta semana.
            game.league.takeIncomingOfferSearch();
            return true;
        }
        if (!game.league.takeIncomingOfferSearch()) return false;
        Supplier<TradeOffer> search = IncomingTradeOfferService.weeklySearch(game.league, club);
        if (search == null) return false;
        run(stage, game, club, "CENTRAL DE TROCAS", true, search, offer -> {
            game.league.queueIncomingTradeOffer(offer);
            if (!IncomingTradeOfferDialog.showPending(stage, game, club)) otherwise.run();
        });
        return true;
    }

    private Drawable crest(Club club) {
        try {
            if (club == null || club.getLogoPath() == null || !Gdx.files.internal(club.getLogoPath()).exists()) return null;
            Texture texture = ClubLogoAssets.load(club.getLogoPath());
            textures.add(texture);
            return new TextureRegionDrawable(texture);
        } catch (RuntimeException unavailable) { return null; }
    }

    @Override public void act(float delta) {
        super.act(delta);
        time += delta;
        boolean motion = Motion.isEnabled();
        if (motion && !partners.isEmpty()) {
            partner.setDrawable(partners.get((int) (time / CLUB_TIME) % partners.size()));
            float phase = time % CLUB_TIME / CLUB_TIME;
            partner.getColor().a = Math.min(1f, Math.min(phase, 1f - phase) * 6f + .25f);
        }
        line.setText(lines[Math.min(lines.length - 1, (int) (time / LINE_TIME))]);
        if (!task.done || motion && time < MINIMUM || getStage() == null) return;
        hide(null);
        finish.run();
    }

    @Override protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage != null) return;
        for (Texture texture : textures) texture.dispose();
        textures.clear();
    }

    /** Pontos que correm de um escudo ao outro, como uma ligação em andamento. */
    private final class Signal extends Widget {
        private final Drawable dot = StyleFactory.createSolid(Color.WHITE);

        @Override public void draw(Batch batch, float parentAlpha) {
            int dots = 13;
            float gap = getWidth() / dots;
            for (int index = 0; index < dots; index++) {
                float wave = Motion.isEnabled() ? .5f + .5f * MathUtils.sin(time * 7f - index * .75f) : .6f;
                Color color = StyleFactory.GOLD;
                batch.setColor(color.r, color.g, color.b, (.18f + .82f * wave) * parentAlpha);
                float size = 6f + 6f * wave;
                dot.draw(batch, getX() + gap * (index + .5f) - size / 2f, getY() + (getHeight() - size) / 2f, size, size);
            }
            batch.setColor(Color.WHITE);
        }
    }

    /** Não há como saber quanto falta: a faixa vai e volta em vez de fingir uma porcentagem. */
    private final class Bar extends Widget {
        private final Drawable solid = StyleFactory.createSolid(Color.WHITE);

        @Override public void draw(Batch batch, float parentAlpha) {
            Color track = StyleFactory.SURFACE_DEEP, fill = StyleFactory.GOLD;
            batch.setColor(track.r, track.g, track.b, parentAlpha);
            solid.draw(batch, getX(), getY(), getWidth(), getHeight());
            float width = getWidth() * .3f, travel = Math.abs((time * .9f + .5f) % 2f - 1f);
            batch.setColor(fill.r, fill.g, fill.b, parentAlpha);
            solid.draw(batch, getX() + (getWidth() - width) * Interpolation.sine.apply(Motion.isEnabled() ? travel : .5f), getY(), width, getHeight());
            batch.setColor(Color.WHITE);
        }
    }
}
