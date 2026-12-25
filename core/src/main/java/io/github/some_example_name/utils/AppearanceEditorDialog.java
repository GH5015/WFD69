package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.PlayerAppearance.Trait;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Criador de imagem do jogador: cada mudança refaz o retrato, que também vale nas cenas 3D. */
public final class AppearanceEditorDialog extends GameDialog {
    private final Player player;
    private final Runnable saved;
    private final PlayerPortrait portrait;
    private final Map<Trait, Label> names = new EnumMap<>(Trait.class);
    private final Map<Trait, Image> swatches = new EnumMap<>(Trait.class);
    private final Map<String, Table> pages = new HashMap<>();
    private final Map<String, TextButton> tabButtons = new LinkedHashMap<>();
    private final Table shown = new Table();
    private final Label feedback;
    private PlayerAppearance look;

    public AppearanceEditorDialog(Skin skin, Player player, Runnable saved) {
        super("APARÊNCIA DO JOGADOR", skin);
        this.player = player;
        this.saved = saved;
        setModal(true);
        look = PlayerAppearance.of(player);
        portrait = new PlayerPortrait(player).large();
        portrait.addListener(new InputListener() {
            private float from, start;
            @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                from = x;
                start = portrait.getYaw();
                return true;
            }
            @Override public void touchDragged(InputEvent event, float x, float y, int pointer) {
                portrait.turn(Math.max(-100f, Math.min(100f, start + (x - from) * .45f)));
            }
        });
        feedback = ScreenUI.createSubtitle(skin, "Arraste o retrato para girar.");
        feedback.setAlignment(Align.center);
        feedback.setWrap(true);

        Table left = new Table();
        Label name = ScreenUI.createBoldValue(skin, player.getName(), Color.WHITE, Align.center);
        name.setEllipsis(true);
        left.add(name).width(430f).padBottom(3f).row();
        left.add(ScreenUI.createSubtitle(skin, player.getNationality() + "  •  " + player.getAge() + " anos")).padBottom(8f).row();
        left.add(portrait).size(430f).row();
        left.add(feedback).width(430f).minHeight(46f).padTop(6f);

        Table right = new Table(), tabs = new Table();
        for (String[] page : new String[][]{{"cabeca", "CABEÇA"}, {"olhos", "OLHOS"}, {"nariz", "NARIZ E BOCA"}, {"rosto", "ROSTO"}}) {
            TextButton tab = ScreenUI.createSecondaryButton(skin, page[1]);
            tab.setName("aba-" + page[0]);
            tab.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { open(page[0]); }
            });
            tabButtons.put(page[0], tab);
            tabs.add(tab).growX().uniformX().height(42f).pad(0f, 3f, 0f, 3f);
        }
        page("cabeca", Trait.SKIN, Trait.CUT, Trait.HAIR, Trait.CURL, Trait.BEARD, Trait.FOREHEAD, Trait.EARS);
        page("olhos", Trait.EYE_MODEL, Trait.EYES, Trait.LIDS, Trait.BROW_MODEL);
        page("nariz", Trait.NOSE_MODEL, Trait.NOSE, Trait.TIP, Trait.MOUTH_MODEL, Trait.LIPS);
        page("rosto", Trait.WIDTH, Trait.JAW_MODEL, Trait.JAW, Trait.MAXILLA, Trait.CHEEKS, Trait.CHIN_MODEL, Trait.CHIN);
        right.add(tabs).growX().padBottom(16f).row();
        right.add(shown).growX().height(7 * 58f).top();
        TextButton surprise = ScreenUI.createSecondaryButton(skin, "SORTEAR O ROSTO");
        surprise.setName("sortear");
        surprise.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { change(look.shuffled(MathUtils.random(Integer.MAX_VALUE - 1))); }
        });
        right.row();
        right.add(surprise).width(260f).height(42f).padTop(10f);
        shown.top();
        getContentTable().add(left).top().padRight(22f);
        getContentTable().add(right).width(620f).top();

        command("SALVAR", true, () -> {
            PlayerAppearance.save(player, look);
            hide();
            if (saved != null) saved.run();
        });
        command("SALVAR IMAGEM", false, this::export);
        command("VOLTAR AO ORIGINAL", false, () -> change(PlayerAppearance.original(player.getName(), player.getNationality())));
        button("CANCELAR", false);
        open("cabeca");
        refresh();
    }

    /** Mostra uma aba; as outras ficam prontas, fora da tela. */
    private void open(String name) {
        shown.clearChildren();
        shown.add(pages.get(name)).growX().top();
        for (Map.Entry<String, TextButton> tab : tabButtons.entrySet()) tab.getValue().setColor(tab.getKey().equals(name) ? StyleFactory.SOFT_YELLOW : Color.WHITE);
    }

    /** Troca a ficha mostrada; só vale fora daqui depois de salvar. */
    public void change(PlayerAppearance next) {
        look = next;
        portrait.preview(look);
        refresh();
    }

    public PlayerAppearance getLook() { return look; }

    private void export() {
        try {
            FileHandle file = PortraitGallery.isAvailable()
                ? PortraitGallery.export(look, player.getAge(), player.getCurrentClub(), portrait.getYaw(), player.getName()) : null;
            tell(file == null ? "O retrato ainda está sendo preparado." : "Imagem salva em " + file.file().getAbsolutePath(), file != null);
        } catch (RuntimeException failure) {
            Gdx.app.error("AppearanceEditorDialog", "Imagem não gravada", failure);
            tell("Não foi possível salvar a imagem.", false);
        }
    }

    private void tell(String text, boolean good) {
        feedback.setText(text);
        feedback.setColor(good ? ScreenUI.SUCCESS : ScreenUI.WARNING);
    }

    private void command(String text, boolean primary, Runnable action) {
        TextButton button = primary ? ScreenUI.createPrimaryButton(getSkin(), text) : ScreenUI.createSecondaryButton(getSkin(), text);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        getButtonTable().add(button);
    }

    private void page(String name, Trait... traits) {
        Table target = new Table();
        pages.put(name, target);
        for (Trait trait : traits) {
            Label label = ScreenUI.createSubtitle(getSkin(), trait.label);
            target.add(label).left().width(220f).height(58f);
            target.add(step(trait, "←", -1)).size(48f, 42f);
            Table middle = new Table();
            Color[] palette = palette(trait);
            if (palette != null) {
                Image swatch = new Image(StyleFactory.createRoundedPanel(Color.WHITE, Color.WHITE));
                swatch.setTouchable(Touchable.disabled);
                swatches.put(trait, swatch);
                middle.add(swatch).size(30f, 18f).padRight(10f);
            }
            Label value = ScreenUI.createBoldValue(getSkin(), "", StyleFactory.SOFT_YELLOW, Align.center);
            names.put(trait, value);
            middle.add(value);
            target.add(middle).growX();
            target.add(step(trait, "→", 1)).size(48f, 42f).row();
        }
    }

    private TextButton step(Trait trait, String symbol, int way) {
        TextButton button = ScreenUI.createSecondaryButton(getSkin(), symbol);
        button.setName(trait.name() + (way > 0 ? "+" : "-"));
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { change(look.with(trait, look.get(trait) + way)); }
        });
        return button;
    }

    private void refresh() {
        for (Trait trait : Trait.values()) {
            names.get(trait).setText(trait.option(look.get(trait)));
            if (swatches.containsKey(trait)) swatches.get(trait).setColor(palette(trait)[look.get(trait)]);
        }
    }

    private static Color[] palette(Trait trait) {
        return trait == Trait.SKIN ? PlayerAppearance.SKINS : trait == Trait.HAIR ? PlayerAppearance.HAIRS : trait == Trait.EYES ? PlayerAppearance.EYES : null;
    }
}
