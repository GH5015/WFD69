package io.github.some_example_name.utils;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;

/**
 * Base de todos os diálogos do jogo: faixa de título com ícone e a cor do assunto, corpo legível,
 * linhas de fatos, botões com o papel de cada ação e Esc para sair do que pode ser cancelado.
 */
public class GameDialog extends Dialog {
    /** Assunto do diálogo: define a cor da faixa e o ícone de reserva. */
    public enum Tone {
        INFO(StyleFactory.GOLD, "informações-50"), SUCCESS(StyleFactory.SUCCESS, "ok-50"),
        WARNING(StyleFactory.WARNING, "alta-prioridade-50"), DANGER(StyleFactory.DANGER, "alta-prioridade-50");

        public final Color color;
        private final String icon;
        Tone(Color color, String icon) { this.color = color; this.icon = icon; }
    }

    private static final float TEXT_WIDTH = 640f;
    private static final float TITLE_HEIGHT = 76f;
    /** Uma linha "Nome: valor" curta vira uma linha de fato. */
    private static final int FACT_NAME = 30, FACT_VALUE = 44;
    private static final String[] DISMISS = {"CANCELAR", "VOLTAR", "FECHAR", "AGORA NÃO", "MANTER"};
    private static final String[] ACKNOWLEDGE = {"OK", "ENTENDI", "CONTINUAR"};
    private static final String[] DESTRUCTIVE = {"EXCLUIR", "REMOVER", "REDUZIR", "DISPENSAR", "SEM SALVAR", "MESMO ASSIM"};
    private static final float SCREEN_MARGIN = 24f;
    private static final float OPENING = 0.26f;

    private final java.util.Set<Integer> keys = new java.util.HashSet<>();
    private float age;
    private boolean dismissible, acknowledged;
    private Object dismissValue, acknowledgeValue;
    private int textButtons;

    public GameDialog(String title, Skin skin) {
        super(title == null ? "" : title, skin);
        applyLayout();
    }

    public GameDialog(String title, Window.WindowStyle style) {
        super(title == null ? "" : title, style);
        applyLayout();
    }

    private void applyLayout() {
        setMovable(false);
        boolean titled = getTitleLabel().getText().length() > 0;
        pad(titled ? TITLE_HEIGHT : 10f, 10f, 10f, 10f);
        if (titled) setTone(toneOf(getTitleLabel().getText().toString()));
        getContentTable().pad(8f, 18f, 6f, 18f);
        getButtonTable().pad(8f, 14f, 10f, 14f);
        getButtonTable().defaults().minWidth(150f).minHeight(48f);
    }

    /** Troca a cor do assunto; sem chamar, ela vem do título. */
    public final GameDialog setTone(Tone tone) {
        String title = getTitleLabel().getText().toString();
        if (title.isEmpty()) return this;
        Table bar = getTitleTable();
        bar.clearChildren();
        bar.pad(10f, 4f, 6f, 4f);
        bar.add(band(getSkin(), tone, iconOf(title, tone), getTitleLabel(), null, null)).grow().minWidth(0f);
        return this;
    }

    /** Faixa de abertura para diálogos que montam o próprio cabeçalho. */
    public static Table band(Skin skin, Tone tone, String icon, String title, String subtitle, Actor right) {
        return band(skin, tone, icon, new Label(title, skin, "font-heading"), subtitle, right);
    }

    private static Table band(Skin skin, Tone tone, String icon, Label title, String subtitle, Actor right) {
        Table band = new Table();
        band.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(tone.color, .13f),
            new Color(StyleFactory.BORDER_SOFT).lerp(tone.color, .45f)));
        band.pad(5f, 10f, 5f, 16f);
        Table medal = new Table();
        medal.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE_DEEP).lerp(tone.color, .22f), tone.color));
        medal.add(new Image(IconTextButton.icon("Icons8/icons8-" + icon + ".png").tint(tone.color))).size(24f);
        band.add(medal).size(42f).padRight(14f);
        Table texts = new Table();
        title.setFontScale(ScreenUI.TEXT_HEADING);
        title.setColor(tone == Tone.INFO ? StyleFactory.YELLOW_TITLE : new Color(StyleFactory.TEXT_PRIMARY).lerp(tone.color, .35f));
        title.setAlignment(Align.left);
        texts.add(title).growX().left();
        if (subtitle != null) {
            Label detail = ScreenUI.createSubtitle(skin, subtitle);
            detail.setEllipsis(true);
            texts.row();
            texts.add(detail).growX().minWidth(0f).left().padTop(2f);
        }
        band.add(texts).growX();
        if (right != null) band.add(right).right().padLeft(16f);
        return band;
    }

    private static Tone toneOf(String title) {
        String text = title.toUpperCase(java.util.Locale.ROOT);
        if (has(text, "ERRO", "EXCLUIR", "REMOVER", "REDUZIR", "VERMELHO", "EXPULS")) return Tone.DANGER;
        if (has(text, "NÃO ", "INDISPONÍVEL", "BLOQUEAD", "INVÁLID", "OBRIGATÓRI", "NINGUÉM", "ATENÇÃO", "SUBSTITUIR SLOT", "SAIR", "NOVA CARREIRA", "MÉDICO"))
            return Tone.WARNING;
        return has(text, "SALVA", "ASSINADO", "RECUPERADA", "CONCLUÍD", "ACEITA") ? Tone.SUCCESS : Tone.INFO;
    }

    private static String iconOf(String title, Tone tone) {
        String text = title.toUpperCase(java.util.Locale.ROOT);
        if (has(text, "EXCLUIR")) return "excluir-50";
        if (has(text, "SAIR")) return "sair-50";
        if (has(text, "SLOT", "SALVAR", "CARREGAR")) return "salvar-50";
        if (tone == Tone.DANGER || tone == Tone.WARNING && !has(text, "NOVA CARREIRA")) return tone.icon;
        if (has(text, "CAMISA", "CAPITÃO", "ESCOLHA", "EXPANSION", "SUBSTITUIÇ")) return "camisa-de-jogador-50";
        if (has(text, "REFORMA", "GRAMADO", "ESTRUTURA", "CAMPO", "FINAL DA")) return "estádio-50";
        if (has(text, "TROCA", "DISPOSIÇÃO", "DARIA CERTO", "NEGOCIA")) return "partilhar-2-50";
        if (has(text, "COMO JOGAR")) return "ideia-50";
        if (has(text, "INTERVALO")) return "relógio-50";
        if (has(text, "FOCO")) return "em-alta-50";
        return tone.icon;
    }

    private static boolean has(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    @Override
    public Dialog text(String text, Label.LabelStyle style) {
        Table body = new Table();
        Table facts = null;
        for (String line : (text == null ? "" : text).split("\\n")) {
            String content = line.trim();
            if (content.isEmpty()) continue;
            int colon = content.indexOf(": ");
            if (colon > 0 && colon <= FACT_NAME && content.length() - colon <= FACT_VALUE && !content.endsWith(".")) {
                if (facts == null) {
                    facts = ScreenUI.createSubtlePanel();
                    facts.setSkin(getSkin());
                    facts.pad(8f, 18f, 8f, 18f);
                    body.add(facts).growX().padTop(body.hasChildren() ? 12f : 0f).row();
                }
                addFact(facts, content.substring(0, colon), content.substring(colon + 2), null);
                continue;
            }
            facts = null;
            boolean name = content.length() <= 40 && content.equals(content.toUpperCase(java.util.Locale.ROOT)) && !content.equals(content.toLowerCase(java.util.Locale.ROOT));
            Label label = name ? new Label(content, getSkin(), "font-title") : new Label(content, style);
            label.setFontScale(name ? ScreenUI.TEXT_VALUE : ScreenUI.TEXT_VALUE);
            // A primeira frase é a mensagem; as seguintes, o contexto.
            label.setColor(name ? StyleFactory.SOFT_YELLOW : body.hasChildren() ? StyleFactory.TEXT_SECONDARY : StyleFactory.TEXT_PRIMARY);
            label.setWrap(true);
            body.add(label).growX().padTop(body.hasChildren() ? 10f : 0f).row();
        }
        getContentTable().add(body).width(TEXT_WIDTH).pad(14f, 12f, 14f, 12f);
        return this;
    }

    /** Painel de fatos: cada par é nome e valor. */
    public static Table facts(Skin skin, String... pairs) {
        Table facts = ScreenUI.createSubtlePanel();
        facts.setSkin(skin);
        facts.pad(8f, 18f, 8f, 18f);
        for (int index = 0; index + 1 < pairs.length; index += 2) addFact(facts, pairs[index], pairs[index + 1], null);
        return facts;
    }

    public static void addFact(Table facts, String name, String value, Color color) {
        facts.add(ScreenUI.createSubtitle(facts.getSkin(), name)).left().padRight(24f).height(32f);
        facts.add(ScreenUI.createBoldValue(facts.getSkin(), value, color == null ? StyleFactory.SOFT_YELLOW : color, Align.right)).right().expandX().height(32f).row();
    }

    /** O papel do botão vem do que ele diz: sair, confirmar ou destruir. */
    @Override
    public Dialog button(String text, Object object, TextButton.TextButtonStyle style) {
        String label = text == null ? "" : text.toUpperCase(java.util.Locale.ROOT);
        boolean dismiss = startsWith(label, DISMISS), acknowledge = startsWith(label, ACKNOWLEDGE);
        textButtons++;
        if (dismiss) { dismissible = true; dismissValue = object; }
        else if (acknowledge) { acknowledged = true; acknowledgeValue = object; }
        return button(dismiss ? ScreenUI.createSecondaryButton(getSkin(), text)
            : has(label, DESTRUCTIVE) ? ScreenUI.createDangerButton(getSkin(), text)
            : ScreenUI.createPrimaryButton(getSkin(), text), object);
    }

    private static boolean startsWith(String text, String... words) {
        for (String word : words) if (text.startsWith(word)) return true;
        return false;
    }

    @Override
    public Dialog key(int keycode, Object object) {
        keys.add(keycode);
        return super.key(keycode, object);
    }

    /** Esc sempre cancela; Enter só confirma quando há um único botão. */
    private void addDefaultKeys() {
        boolean single = textButtons == 1 && getButtonTable().getChildren().size == 1;
        if (!keys.contains(Input.Keys.ESCAPE)) {
            if (dismissible) key(Input.Keys.ESCAPE, dismissValue);
            else if (acknowledged && single) key(Input.Keys.ESCAPE, acknowledgeValue);
        }
        if (single && !keys.contains(Input.Keys.ENTER) && (dismissible || acknowledged))
            key(Input.Keys.ENTER, dismissible ? dismissValue : acknowledgeValue);
    }

    @Override
    public Dialog show(Stage stage) {
        // A moldura é sempre a da janela: um segundo quadro no conteúdo
        // deixava os botões fora dele e a borda duplicada.
        if (StyleFactory.isDialogBoard(getContentTable().getBackground())) {
            getContentTable().setBackground((Drawable) null);
        }
        addDefaultKeys();
        Action opening = openingAction();
        if (opening == null) super.show(stage);
        else super.show(stage, opening);
        keepInside(stage);
        return this;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (age < OPENING) age += delta;
    }

    /**
     * Abre com um leve salto. A escala existe só durante o desenho: posição,
     * tamanho e área de clique já são os definitivos.
     */
    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (age >= OPENING || !Motion.isEnabled()) {
            super.draw(batch, parentAlpha);
            return;
        }
        // O Window só desenha o título no lugar certo com a transformação ligada.
        boolean transformed = isTransform();
        setOrigin(Align.center);
        setScale(Interpolation.swingOut.apply(0.92f, 1f, age / OPENING));
        setTransform(true);
        super.draw(batch, parentAlpha);
        setTransform(transformed);
        setScale(1f);
    }

    /** Entrada própria do diálogo; null usa o fade padrão. */
    protected Action openingAction() { return null; }

    /** Garante que nenhum diálogo passe das bordas da tela. */
    private void keepInside(Stage stage) {
        float width = Math.min(getWidth(), stage.getWidth() - SCREEN_MARGIN * 2f);
        float height = Math.min(getHeight(), stage.getHeight() - SCREEN_MARGIN * 2f);
        if (width != getWidth() || height != getHeight()) setSize(width, height);
        setPosition(Math.round((stage.getWidth() - width) / 2f), Math.round((stage.getHeight() - height) / 2f));
    }
}
