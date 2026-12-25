package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;

/** Retrato de frente do jogador, com a camisa do clube, sobre um cartão discreto. */
public final class PlayerPortrait extends Widget {
    private static final Color SHADE = Color.valueOf("56686A");

    private final Player player;
    private final String name, country;
    private Club club;
    private PlayerAppearance look;
    private int age;
    private boolean large, framed = true;
    private float yaw, shown;
    private PortraitGallery.Shot shot, last;
    private int revision = -1;
    private Drawable frame;

    public PlayerPortrait(Player player) { this(player, player == null ? null : player.getCurrentClub()); }

    public PlayerPortrait(Player player, Club club) {
        this.player = player;
        this.name = null;
        this.country = null;
        this.club = club;
    }

    /** Para históricos, que guardam só o nome. */
    public PlayerPortrait(String name, String country, Club club, int age) {
        this.player = null;
        this.name = name;
        this.country = country;
        this.club = club;
        this.age = age;
    }

    /** Quem ainda está no clube aparece como ele é; os demais, pelo nome. */
    public static PlayerPortrait named(String name, Club club, int age) {
        if (club != null) for (Player player : club.getSquad()) if (player.getName().equals(name)) return new PlayerPortrait(player, club);
        return new PlayerPortrait(name, null, club, age);
    }

    /** Retrato ao lado do nome, para as linhas de tabela. */
    public static Table beside(Player player, float size, Actor name) {
        Table pair = new Table();
        pair.add(new PlayerPortrait(player)).size(size).padRight(8f);
        if (name instanceof Label) ((Label) name).setEllipsis(true);
        pair.add(name).growX().minWidth(0f).left();
        return pair;
    }

    /** Foto grande, para perfil e destaques. */
    public PlayerPortrait large() { large = true; return this; }
    /** Só a figura, sem o cartão atrás. */
    public PlayerPortrait bare() { framed = false; return this; }

    /** Mostra uma ficha ainda não gravada. */
    public void preview(PlayerAppearance look) { this.look = look; shot = null; }
    public void turn(float yaw) {
        if (Math.round(yaw) == Math.round(this.yaw)) return;
        this.yaw = yaw;
        shot = null;
    }
    public float getYaw() { return yaw; }
    /** Verdadeiro quando a foto de verdade já está na tela. */
    public boolean isDeveloped() { return shot != null && shot.texture() != null; }

    @Override public float getPrefWidth() { return large ? 250f : 46f; }
    @Override public float getPrefHeight() { return getPrefWidth(); }
    @Override public float getMinWidth() { return 0f; }
    @Override public float getMinHeight() { return 0f; }

    @Override public void act(float delta) {
        super.act(delta);
        PortraitGallery.work();
        if (isDeveloped()) shown = Motion.isEnabled() ? Math.min(1f, shown + delta * 5f) : 1f;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        if (shot == null || revision != PlayerAppearance.revision()) {
            revision = PlayerAppearance.revision();
            PlayerAppearance current = look != null ? look : player != null ? PlayerAppearance.of(player) : PlayerAppearance.of(name, country);
            if (isDeveloped()) last = shot;
            shot = PortraitGallery.find(current, player != null ? player.getAge() : age, club, large ? PortraitGallery.LARGE : PortraitGallery.SMALL, yaw);
        }
        PortraitGallery.want(shot);
        Color tint = getColor();
        float alpha = tint.a * parentAlpha, side = Math.min(getWidth(), getHeight());
        float x = getX() + (getWidth() - side) / 2f, y = getY() + (getHeight() - side) / 2f;
        if (framed) {
            if (frame == null) frame = StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE_DEEP).lerp(StyleFactory.TEXT_MUTED, .22f), StyleFactory.BORDER_SOFT);
            batch.setColor(1f, 1f, 1f, alpha);
            frame.draw(batch, x, y, side, side);
            float inset = Math.max(1.5f, side * .022f);
            x += inset; y += inset; side -= inset * 2f;
        }
        Texture ready = shot.texture();
        float fade = ready == null ? 0f : MathUtils.clamp(shown, 0f, 1f);
        Texture before = last == null ? null : last.texture();
        if (ready != null && before != null) fade = 1f;
        if (ready == null && before != null) { ready = before; fade = 1f; PortraitGallery.want(last); }
        if (fade < 1f) {
            batch.setColor(SHADE.r, SHADE.g, SHADE.b, alpha * (1f - fade) * .8f);
            batch.draw(PortraitGallery.blank(), x, y, side, side);
        }
        if (ready != null && fade > 0f) {
            int source = batch.getBlendSrcFunc(), target = batch.getBlendDstFunc();
            float strength = alpha * fade;
            batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
            batch.setColor(tint.r * strength, tint.g * strength, tint.b * strength, strength);
            batch.draw(ready, x, y, side, side, 0f, 0f, 1f, 1f);
            batch.setBlendFunction(source, target);
        }
        batch.setColor(Color.WHITE);
    }
}
